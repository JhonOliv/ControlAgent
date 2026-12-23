package com.agentControl.controlAgent.services;

import com.agentControl.controlAgent.models.*;
import com.agentControl.controlAgent.repositories.AgentExecutionRepository;
import com.agentControl.controlAgent.repositories.ChatMemoryRepository;
import com.agentControl.controlAgent.repositories.ExecutionProcessRepository;
import com.agentControl.controlAgent.repositories.ExecutionRepository;
import com.agentControl.controlAgent.repositories.ProjectsRepository;
import com.agentControl.controlAgent.repositories.TaskRepository;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class DevBackendToolServices implements AgentExecutionToolsBackEnd, AgentExecutionToolGitHub {

    private static final List<String> COMANDOS_PERMITIDOS = List.of("mvn", "java", "git");
    private static final int MAX_OUTPUT_CHARS = 8000;
    private static final int MAX_LOG_CHARS = 255;
    private static final long COMMAND_TIMEOUT_SECONDS = 60;
    private static final long GIT_TIMEOUT_SECONDS = 30;


    @Value("${agent.workspace.root}")
    private String workspaceRoot;

    @Value("${agent.db.admin.url}")
    private String adminDbUrl;

    @Value("${agent.db.admin.username}")
    private String adminDbUser;

    @Value("${agent.db.admin.password:}")
    private String adminDbPassword;

    @Value("${agent.db.host:localhost}")
    private String dbHost;

    @Value("${agent.db.port}")
    private String dbPort;

    @Value("${agent.git.org}")
    private String gitOrg;

    @Value("${agent.git.username}")
    private String gitUsername;

    @Value("${agent.git.email}")
    private String gitEmail;

    @Value("${agent.git.token}")
    private String gitToken;

    // Guarda se o último `mvn test` da sessão passou (trava para READY_FOR_REVIEW e git push)
    private final Map<String, Boolean> ultimoTestePassou = new ConcurrentHashMap<>();

    private final ProjectsRepository projectRepository;
    private final TaskRepository taskRepository;
    private final ExecutionProcessRepository executionProcessRepository;
    private final ExecutionRepository executionRepository;
    private final AgentExecutionRepository agentExecutionRepository;
    private final ChatMemoryRepository chatSessionRepository;

   
    public DevBackendToolServices(ProjectsRepository projectRepository, TaskRepository taskRepository,
			ExecutionRepository executionRepository, ExecutionProcessRepository executionProcessRepository,
			AgentExecutionRepository agentExecutionRepository, ChatMemoryRepository chatSessionRepository) {
		
		this.projectRepository = projectRepository;
		this.taskRepository = taskRepository;
		this.executionProcessRepository = executionProcessRepository;
		this.executionRepository = executionRepository;
		this.agentExecutionRepository = agentExecutionRepository;
		this.chatSessionRepository = chatSessionRepository;
	}
    
    

	@Override
    @Tool("Busca a próxima task BACKEND liberada (status READY), incluindo logs de execuções anteriores.")
    public String buscarProximaTaskBackend(@ToolMemoryId String sessionId) {
        return buscarProximaTask(sessionId);
    }

    @Override
    public String buscarProximaTask(String sessionId) {
        String slug = obterSlugDaSessao(sessionId);
        try {
            // TODO: Substitua pela query real:
            Projects project = projectRepository.findBySlug(slug)
                   .orElseThrow(() -> new IllegalArgumentException("Projeto não encontrado: " + slug));
            Tasks proxima = taskRepository.findByProjectIdOrderByCreateAtAsc(project.getId()).stream()
                  .filter(t -> t.getStatusTask() == Status.READY)
                    .findFirst().orElse(null);
             if (proxima == null) return "Nenhuma task READY disponível no projeto '" + slug + "'.";
             String logs = executionProcessRepository.findTop5ByTaskIdOrderByIdExecProcDesc(proxima.getId())
                   .stream().map(ep -> "- " + ep.getLogExcution()).collect(Collectors.joining("\n"));
            return "Consulta realizada para o projeto '" + slug + "'. Conecte o TaskRepository e ExecutionProcessRepository.";
        } catch (Exception e) {
            return registrarPontoAnaliseJhonatan(sessionId, null, "BUSCAR_PROXIMA_TASK", e.getMessage());
        }
    }

    @Override
    @Tool("Atualiza o status de uma task para IN_PROGRESS antes de iniciar a implementação.")
    public String iniciarTask(
            @ToolMemoryId String sessionId,
            @P("ID da task") String taskId) {

        ultimoTestePassou.put(sessionId, false);
        // TODO: Validar se a task pertence ao projeto da sessão e atualizar statusTask para Status.IN_PROGRESS
        return "Task " + taskId + " marcada como " + Status.IN_PROGRESS + ".";
    }

    @Override
    @Tool("Finaliza a task com sucesso: grava registro em Execution/ExecutionProcess e move a task para READY_FOR_REVIEW.")
    public String concluirTaskParaRevisao(
            @ToolMemoryId String sessionId,
            @P("ID da task") String taskId,
            @P("Resumo técnico curto do que foi implementado") String resumo,
            @P("Contrato da API (rotas, header Bearer JWT, roles exigidas, payloads JSON e status codes)") String contratoOuEvidencia,
            @P("Link do Swagger (ex: http://localhost:8080/swagger-ui.html)") String linkValidacao) {

        if (!Boolean.TRUE.equals(ultimoTestePassou.get(sessionId))) {
            return "BLOQUEADO: Execute `mvn test` com sucesso (Exit code: 0) antes de mover a task para READY_FOR_REVIEW.";
        }

        // TODO:
        // 1. Validar se a task pertence ao projeto da sessão
        // 2. Gravar Execution (ExecutionStatus = Status.READY_FOR_REVIEW) e ExecutionProcess (log truncado em 255 chars)
        // 3. Atualizar task.setStatusTask(Status.READY_FOR_REVIEW)
        return "Task " + taskId + " concluída e movida para " + Status.READY_FOR_REVIEW + ". Validação: " + linkValidacao;
    }

    @Override
    @Tool("Registra bloqueio ou falha após tentativas: grava em Execution/ExecutionProcess e move a task para BLOCKED.")
    public String registrarBloqueioTask(
            @ToolMemoryId String sessionId,
            @P("ID da task") String taskId,
            @P("Descrição objetiva do erro ou definição pendente") String motivo) {

        return registrarPontoAnaliseJhonatan(sessionId, taskId, "BLOQUEIO_MANUAL", motivo);
    }

    // =========================================================================
    // 2. WORKSPACE ISOLADO
    // =========================================================================

    @Override
    @Tool("Lista arquivos e diretórios dentro do workspace do projeto backend.")
    public String listarArquivos(
            @ToolMemoryId String sessionId,
            @P("Caminho relativo dentro do projeto (use '' ou '.' para raiz)") String subDir) {
        try {
            String slug = obterSlugDaSessao(sessionId);
            Path base = resolveSafePath(slug, ".");
            Path target = resolveSafePath(slug, (subDir == null || subDir.isBlank()) ? "." : subDir);

            if (!Files.exists(target)) {
                return "Diretório não encontrado: " + subDir;
            }

            try (Stream<Path> stream = Files.walk(target, 4)) {
                String list = stream
                        .filter(p -> !p.toString().contains(".git") && !p.toString().contains("target"))
                        .map(p -> base.relativize(p).toString())
                        .filter(s -> !s.isBlank())
                        .sorted()
                        .limit(200)
                        .collect(Collectors.joining("\n"));
                return list.isEmpty() ? "(workspace vazio)" : list;
            }
        } catch (Exception e) {
            return "Erro ao listar arquivos: " + e.getMessage();
        }
    }

    @Override
    @Tool("Lê o conteúdo de um arquivo dentro do workspace do projeto.")
    public String lerArquivo(
            @ToolMemoryId String sessionId,
            @P("Caminho relativo do arquivo (ex: src/main/java/App.java)") String relativePath) {
        if (isEnvFile(relativePath)) {
            return "Acesso negado: leitura de arquivos .env não é permitida.";
        }
        try {
            Path file = resolveSafePath(obterSlugDaSessao(sessionId), relativePath);
            if (!Files.exists(file) || Files.isDirectory(file)) {
                return "Arquivo não encontrado: " + relativePath;
            }
            return truncar(Files.readString(file, StandardCharsets.UTF_8), MAX_OUTPUT_CHARS, "\n... [conteúdo truncado]", false);
        } catch (Exception e) {
            return "Erro ao ler arquivo: " + e.getMessage();
        }
    }

    @Override
    @Tool("Cria ou sobrescreve um arquivo de código, Swagger ou teste dentro do workspace do projeto.")
    public String escreverArquivo(
            @ToolMemoryId String sessionId,
            @P("Caminho relativo do arquivo") String relativePath,
            @P("Conteúdo completo do arquivo") String content) {
        if (isEnvFile(relativePath)) {
            return "Acesso negado: escrita em arquivos .env não é permitida.";
        }
        try {
            Path file = resolveSafePath(obterSlugDaSessao(sessionId), relativePath);
            Files.createDirectories(file.getParent());
            Files.writeString(file, content, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            return "Arquivo salvo com sucesso: " + relativePath;
        } catch (Exception e) {
            return "Erro ao escrever arquivo: " + e.getMessage();
        }
    }

    // =========================================================================
    // 3. TERMINAL CONTROLADO (MAVEN / JAVA / GIT)
    // =========================================================================

    @Override
    @Tool("Executa um comando permitido no terminal dentro do diretório do projeto backend (permitidos: mvn, java, git).")
    public String executarComando(
            @ToolMemoryId String sessionId,
            @P("Comando completo (ex: mvn test)") String comando) {

        String trimmed = comando == null ? "" : comando.trim();
        if (trimmed.isEmpty()) {
            return "Erro: comando vazio.";
        }

        String primeiroToken = trimmed.split("\\s+")[0];
        if (!COMANDOS_PERMITIDOS.contains(primeiroToken)) {
            return "Erro: comando '" + primeiroToken + "' não permitido. Permitidos: " + COMANDOS_PERMITIDOS;
        }

        try {
            Path projectDir = resolveSafePath(obterSlugDaSessao(sessionId), ".");
            Files.createDirectories(projectDir);

            boolean isWindows = System.getProperty("os.name").toLowerCase().contains("win");
            ProcessBuilder pb = isWindows
                    ? new ProcessBuilder("cmd.exe", "/c", trimmed)
                    : new ProcessBuilder("sh", "-c", trimmed);
            pb.directory(projectDir.toFile());
            pb.redirectErrorStream(true);

            Process process = pb.start();
            if (!process.waitFor(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                return "Erro: comando excedeu o timeout de " + COMMAND_TIMEOUT_SECONDS + "s.";
            }

            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            output = truncar(output, MAX_OUTPUT_CHARS, "... [saída truncada]\n", true);
            int exitCode = process.exitValue();

            if (trimmed.startsWith("mvn") && trimmed.contains("test")) {
                ultimoTestePassou.put(sessionId, exitCode == 0);
            }

            return "Exit code: " + exitCode + "\nSaída:\n" + sanitizarSaidaGit(output);
        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            return "Erro ao executar comando: " + sanitizarSaidaGit(e.getMessage());
        }
    }

    // =========================================================================
    // 4. BANCO ISOLADO, .ENV E APPLICATION.PROPERTIES
    // =========================================================================

    @Override
    @Tool("Cria um banco PostgreSQL isolado para o projeto, gera .env (protegido no .gitignore) e configura application.properties e application-test.properties (H2).")
    public String provisionarBancoEConfiguracao(@ToolMemoryId String sessionId) {
        String rawSlug = obterSlugDaSessao(sessionId);
        String safeSlug = rawSlug.toLowerCase().replaceAll("[^a-z0-9]", "_");
        String dbName = "db_" + safeSlug;
        String dbUser = "usr_" + safeSlug;
        String dbPassword = gerarSenhaSegura();
        String jwtSecret = gerarJwtSecret();

        try {
            try (Connection conn = DriverManager.getConnection(adminDbUrl, adminDbUser, adminDbPassword);
                 Statement stmt = conn.createStatement()) {

                stmt.execute("DO $$ BEGIN " +
                        "IF NOT EXISTS (SELECT FROM pg_catalog.pg_roles WHERE rolname = '" + dbUser + "') THEN " +
                        "CREATE ROLE " + dbUser + " WITH LOGIN PASSWORD '" + dbPassword + "'; " +
                        "END IF; END $$;");

                try (ResultSet rs = stmt.executeQuery("SELECT 1 FROM pg_database WHERE datname = '" + dbName + "'")) {
                    if (!rs.next()) {
                        stmt.execute("CREATE DATABASE " + dbName + " OWNER " + dbUser);
                    }
                }
            }

            Path projectDir = resolveSafePath(rawSlug, ".");
            Files.createDirectories(projectDir);

            atualizarGitignore(projectDir);

            String dbUrl = "jdbc:postgresql://" + dbHost + ":" + dbPort + "/" + dbName;
            String envContent = """
                    DB_URL=%s
                    DB_USER=%s
                    DB_PASSWORD=%s
                    JWT_SECRET=%s
                    """.formatted(dbUrl, dbUser, dbPassword, jwtSecret);
            Files.writeString(projectDir.resolve(".env"), envContent, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);

            Path mainResources = projectDir.resolve("src/main/resources");
            Files.createDirectories(mainResources);
            String appProps = """
                    spring.application.name=%s
                    spring.datasource.url=${DB_URL}
                    spring.datasource.username=${DB_USER}
                    spring.datasource.password=${DB_PASSWORD}
                    spring.jpa.hibernate.ddl-auto=update
                    spring.jpa.show-sql=false
                    jwt.secret=${JWT_SECRET}
                    jwt.expiration-ms=86400000
                    """.formatted(rawSlug);
            Files.writeString(mainResources.resolve("application.properties"), appProps, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);

            Path testResources = projectDir.resolve("src/test/resources");
            Files.createDirectories(testResources);
            String testProps = """
                    spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1
                    spring.datasource.driver-class-name=org.h2.Driver
                    spring.datasource.username=sa
                    spring.datasource.password=
                    spring.jpa.hibernate.ddl-auto=create-drop
                    jwt.secret=test-secret-key-for-unit-tests-only-change-in-prod-123456
                    jwt.expiration-ms=3600000
                    """;
            Files.writeString(testResources.resolve("application-test.properties"), testProps, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);

            return "Banco isolado '" + dbName + "' criado. Arquivos .env, .gitignore, application.properties e application-test.properties (H2) configurados.";
        } catch (Exception e) {
            return registrarPontoAnaliseJhonatan(sessionId, null, "PROVISIONAR_BANCO",
                    "Falha ao provisionar banco '" + dbName + "': " + e.getMessage());
        }
    }

    // =========================================================================
    // 5. GERENCIAMENTO DE REPOSITÓRIO GIT / GITHUB
    // =========================================================================

    @Override
    @Tool("Cria um novo repositório dentro da organização configurada no GitHub e vincula a URL ao projeto.")
    public String criarRepositorioNaOrganizacao(
            @ToolMemoryId String sessionId,
            @P("ID da task atual (opcional)") String taskId,
            @P("Descrição do repositório") String descricao,
            @P("true para privado, false para público") boolean privado) {

        String slug = obterSlugDaSessao(sessionId);
        String repoName = slug.toLowerCase().replaceAll("[^a-z0-9-]", "-");
        String url = "https://api.github.com/orgs/" + gitOrg + "/repos";

        Map<String, Object> body = Map.of(
                "name", repoName,
                "description", (descricao != null && !descricao.isBlank()) ? descricao : "Projeto gerado pelo ControlAgent",
                "private", privado,
                "auto_init", false
        );

        try {
            Map<?, ?> response = RestClient.create()
                    .post()
                    .uri(url)
                    .header("Authorization", "Bearer " + gitToken)
                    .header("Accept", "application/vnd.github+json")
                    .body(body)
                    .retrieve()
                    .body(Map.class);

            String cloneUrl = response != null ? (String) response.get("clone_url") : null;
            if (cloneUrl == null || cloneUrl.isBlank()) {
                return registrarPontoAnaliseJhonatan(sessionId, taskId, "CRIAR_REPOSITORIO_GITHUB",
                        "GitHub API não retornou clone_url para '" + repoName + "'.");
            }

            salvarRepositoryUrlNoProjeto(slug, cloneUrl);
            return "Repositório criado e vinculado com sucesso: " + cloneUrl;
        } catch (Exception e) {
            return registrarPontoAnaliseJhonatan(sessionId, taskId, "CRIAR_REPOSITORIO_GITHUB",
                    "Erro ao criar repo '" + repoName + "' na org '" + gitOrg + "': " + sanitizarSaidaGit(e.getMessage()));
        }
    }

    @Override
    @Tool("Verifica o status atual do repositório Git local (branch atual, arquivos modificados e remote).")
    public String verificarStatusRepositorio(@ToolMemoryId String sessionId) {
        String slug = obterSlugDaSessao(sessionId);
        try {
            Path projectDir = resolveSafePath(slug, ".");
            if (!Files.exists(projectDir.resolve(".git"))) {
                return "Repositório Git ainda não inicializado neste workspace.";
            }

            String branch = executarGitInterno(projectDir, "git", "branch", "--show-current").trim();
            String status = executarGitInterno(projectDir, "git", "status", "-s");
            String remote = executarGitInterno(projectDir, "git", "remote", "-v");

            return "Branch atual: " + (branch.isEmpty() ? "(sem commit inicial)" : branch)
                    + "\nRemote:\n" + sanitizarSaidaGit(remote)
                    + "\nAlterações:\n" + (status.isBlank() ? "(working tree clean)" : status);
        } catch (Exception e) {
            return registrarPontoAnaliseJhonatan(sessionId, null, "GIT_STATUS",
                    "Erro ao verificar status do Git: " + sanitizarSaidaGit(e.getMessage()));
        }
    }

    @Override
    @Tool("Alterna para uma branch existente ou cria uma nova branch no workspace do projeto.")
    public String gerenciarBranch(
            @ToolMemoryId String sessionId,
            @P("Nome da branch (ex: develop, feat/auth-jwt)") String nomeBranch,
            @P("true para criar/recriar, false para alternar") boolean criarNova) {

        String slug = obterSlugDaSessao(sessionId);
        String safeBranch = sanitizarNomeBranch(nomeBranch);
        if (safeBranch.isBlank()) {
            return "Erro: nome de branch inválido.";
        }

        try {
            Path projectDir = resolveSafePath(slug, ".");
            if (!Files.exists(projectDir.resolve(".git"))) {
                executarGitInterno(projectDir, "git", "init");
            }

            String out = criarNova
                    ? executarGitInterno(projectDir, "git", "checkout", "-B", safeBranch)
                    : executarGitInterno(projectDir, "git", "checkout", safeBranch);

            if (contemErroGit(out)) {
                return registrarPontoAnaliseJhonatan(sessionId, null, "GIT_BRANCH",
                        "Falha ao gerenciar branch '" + safeBranch + "': " + sanitizarSaidaGit(out));
            }

            return "Branch '" + safeBranch + "' pronta.\n" + sanitizarSaidaGit(out);
        } catch (Exception e) {
            return registrarPontoAnaliseJhonatan(sessionId, null, "GIT_BRANCH",
                    "Exceção ao gerenciar branch '" + safeBranch + "': " + sanitizarSaidaGit(e.getMessage()));
        }
    }

    @Override
    @Tool("Faz git add, commit e push das alterações da task para o GitHub da organização. Cria o repo se ainda não existir, bloqueia .env e registra erros para análise do Jhonatan.")
    public String publicarAlteracoesGit(
            @ToolMemoryId String sessionId,
            @P("ID da task finalizada") String taskId,
            @P("Branch de destino (ex: develop ou main)") String branch,
            @P("Mensagem de commit semântica") String mensagemCommit) {

        if (!Boolean.TRUE.equals(ultimoTestePassou.get(sessionId))) {
            return registrarPontoAnaliseJhonatan(sessionId, taskId, "GIT_PUSH_BLOQUEADO",
                    "Tentativa de push sem `mvn test` aprovado (Exit code 0).");
        }

        String slug = obterSlugDaSessao(sessionId);
        String repositoryUrl = obterRepositoryUrlDoProjeto(slug);
        if (repositoryUrl == null || repositoryUrl.isBlank() || repositoryUrl.equalsIgnoreCase("PENDING")) {
            String criacao = criarRepositorioNaOrganizacao(sessionId, taskId, "Repositório do projeto " + slug, true);
            if (criacao.startsWith("REQUER_ANALISE")) {
                return criacao;
            }
            repositoryUrl = obterRepositoryUrlDoProjeto(slug);
        }

        String safeBranch = sanitizarNomeBranch((branch == null || branch.isBlank()) ? "develop" : branch);
        String safeMessage = (mensagemCommit == null || mensagemCommit.isBlank())
                ? "feat: conclui task " + taskId
                : mensagemCommit.replace("\"", "'");

        try {
            Path projectDir = resolveSafePath(slug, ".");
            if (!Files.exists(projectDir.resolve(".git"))) {
                executarGitInterno(projectDir, "git", "init");
            }

            executarGitInterno(projectDir, "git", "config", "user.name", gitUsername);
            executarGitInterno(projectDir, "git", "config", "user.email", gitEmail);

            String cleanUrl = repositoryUrl.replace("https://", "").replace("http://", "");
            String authUrl = "https://" + gitUsername + ":" + gitToken + "@" + cleanUrl;
            executarGitInterno(projectDir, "git", "remote", "remove", "origin");
            executarGitInterno(projectDir, "git", "remote", "add", "origin", authUrl);

            executarGitInterno(projectDir, "git", "checkout", "-B", safeBranch);
            executarGitInterno(projectDir, "git", "add", ".");
            executarGitInterno(projectDir, "git", "reset", "HEAD", ".env");

            String commitOut = executarGitInterno(projectDir, "git", "commit", "-m", safeMessage);
            String pushOut = executarGitInterno(projectDir, "git", "push", "-u", "origin", safeBranch);

            executarGitInterno(projectDir, "git", "remote", "set-url", "origin", repositoryUrl);

            if (contemErroGit(pushOut)) {
                return registrarPontoAnaliseJhonatan(sessionId, taskId, "GIT_PUSH_ERROR",
                        "Erro no push para '" + safeBranch + "': " + sanitizarSaidaGit(pushOut));
            }

            return "Código enviado para '" + safeBranch + "' com sucesso.\nCommit: " + safeMessage
                    + "\nResumo:\n" + sanitizarSaidaGit(commitOut + "\n" + pushOut);
        } catch (Exception e) {
            return registrarPontoAnaliseJhonatan(sessionId, taskId, "GIT_PUSH_EXCEPTION",
                    "Exceção ao publicar no GitHub: " + sanitizarSaidaGit(e.getMessage()));
        }
    }

    // =========================================================================
    // HELPERS PRIVADOS
    // =========================================================================

    private void atualizarGitignore(Path projectDir) throws IOException {
        Path gitignore = projectDir.resolve(".gitignore");
        String content = Files.exists(gitignore) ? Files.readString(gitignore, StandardCharsets.UTF_8) : "";
        if (!content.contains(".env")) {
            content = (content.trim() + "\n\n# Secrets\n.env\n.env.*\ntarget/\n").trim() + "\n";
            Files.writeString(gitignore, content, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        }
    }

    private String registrarPontoAnaliseJhonatan(String sessionId, String taskId, String etapa, String detalheErro) {
        String msg = "[ANALISE JHONATAN] " + etapa + ": " + sanitizarSaidaGit(detalheErro);
        msg = truncar(msg, MAX_LOG_CHARS, "", false);

        return "REQUER_ANALISE: " + msg + " (pare tentativas nesta etapa).";
    }

    private String executarGitInterno(Path dir, String... comando) throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(comando);
        pb.directory(dir.toFile());
        pb.redirectErrorStream(true);
        Process p = pb.start();
        if (!p.waitFor(GIT_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            p.destroyForcibly();
            return "error: comando git excedeu o timeout de " + GIT_TIMEOUT_SECONDS + "s.";
        }
        return new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    }

    private Path resolveSafePath(String projectSlug, String relativePath) {
        Path baseDir = Paths.get(workspaceRoot, projectSlug).toAbsolutePath().normalize();
        Path targetPath = baseDir.resolve(relativePath).normalize();
        if (!targetPath.startsWith(baseDir)) {
            throw new SecurityException("Acesso negado: tentativa de sair do workspace do projeto.");
        }
        return targetPath;
    }

    private boolean isEnvFile(String path) {
        return path != null && (path.endsWith(".env") || path.contains(".env."));
    }

    private boolean contemErroGit(String output) {
        String lower = output == null ? "" : output.toLowerCase();
        return lower.contains("error:") || lower.contains("fatal:") || lower.contains("rejected");
    }

    private String sanitizarNomeBranch(String nomeBranch) {
        return nomeBranch == null ? "" : nomeBranch.replaceAll("[^a-zA-Z0-9/_-]", "");
    }

    private String sanitizarSaidaGit(String texto) {
        if (texto == null) return "";
        return (gitToken != null && !gitToken.isBlank()) ? texto.replace(gitToken, "***") : texto;
    }

    private String truncar(String texto, int max, String sufixoOuPrefixo, boolean manterFinal) {
        if (texto == null || texto.length() <= max) return texto == null ? "" : texto;
        return manterFinal
                ? sufixoOuPrefixo + texto.substring(texto.length() - max)
                : texto.substring(0, max) + sufixoOuPrefixo;
    }

    private String gerarSenhaSegura() {
        byte[] bytes = new byte[16];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String gerarJwtSecret() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    private String obterSlugDaSessao(String sessionId) {
        return sessionId;
    }

    private String obterRepositoryUrlDoProjeto(String slug) {
       return projectRepository.findBySlug(slug).map(Projects::getRepositoryURL).orElse(null);
    }

    private void salvarRepositoryUrlNoProjeto(String slug, String cloneUrl) {
         projectRepository.findBySlug(slug).ifPresent(p -> { p.setRepositoryURL(cloneUrl); projectRepository.save(p); });
    }

    @Override
    @Tool("Atualiza o status de uma task para IN_PROGRESS antes de iniciar a implementação e reseta a trava de testes.")
    public String iniciarTaskGitHub(
            @ToolMemoryId String sessionId,
            @P("ID UUID da task") String taskId) {

        ultimoTestePassou.put(sessionId, false);
        try {
            Tasks task = obterTaskDoProjeto(sessionId, taskId);
            task.setStatusTask(Status.IN_PROGRESS);
            taskRepository.save(task);

            registrarExecucao(task, Status.IN_PROGRESS, "Task iniciada pelo DevBackend.");
            return "Task '" + task.getTitle() + "' (" + taskId + ") marcada como " + Status.IN_PROGRESS + ".";
        } catch (Exception e) {
            return registrarPontoAnaliseJhonatan(sessionId, taskId, "INICIAR_TASK", e.getMessage());
        }
    }
		
		private Tasks obterTaskDoProjeto(String sessionId, String taskId) {
	        String slug = obterSlugDaSessao(sessionId);
	        Projects project = projectRepository.findBySlug(slug)
	                .orElseThrow(() -> new IllegalArgumentException("Projeto não encontrado: " + slug));

	        Tasks task = taskRepository.findById(taskId)
	                .orElseThrow(() -> new IllegalArgumentException("Task não encontrada: " + taskId));

	        if (!task.getProject().getId().equals(project.getId())) {
	            throw new SecurityException("Task " + taskId + " não pertence ao projeto " + slug + ".");
	        }
	        return task;
	    }

	    private void registrarExecucao(Tasks task, Status status, String log) {
	        String logTruncado = truncar(sanitizarSaidaGit(log), MAX_LOG_CHARS, "", false);

	        Execution execution = new Execution();
	        execution.setTask(task);
	        execution.setExecutionStatus(status);
	        executionRepository.save(execution);

	        Projects project = task.getProject();
	        if (project != null) {
	            agentExecutionRepository.findFirstByProjectIdAndTaskId(project.getId(), task.getId())
	                    .ifPresent(agentExec -> {
	                        ExecutionProcess proc = new ExecutionProcess();
	                        proc.setAgent(agentExec);
	                        proc.setProject(project);
	                        proc.setTask(task);
	                        proc.setLogExcution(logTruncado);
	                        executionProcessRepository.save(proc);
	                    });
	        }
	    }
	    
}