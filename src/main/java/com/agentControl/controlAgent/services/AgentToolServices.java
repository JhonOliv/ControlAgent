package com.agentControl.controlAgent.services;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.agentControl.controlAgent.DTOs.request.DtoRequestChatMemory;
import com.agentControl.controlAgent.DTOs.request.ProjectDtoRequest;
import com.agentControl.controlAgent.DTOs.request.TaskDtoRequest;
import com.agentControl.controlAgent.models.ChatMemories;
import com.agentControl.controlAgent.models.Projects;
import com.agentControl.controlAgent.models.Status;
import com.agentControl.controlAgent.models.Tasks;
import com.agentControl.controlAgent.repositories.ChatMemoryRepository;
import com.agentControl.controlAgent.repositories.ProjectsRepository;
import com.agentControl.controlAgent.repositories.TaskRepository;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;

@Component
public class AgentToolServices {

    private static final Pattern NON_SLUG = Pattern.compile("[^a-z0-9]+");

    private final ProjectsRepository projectsRepository;
    private final TaskRepository taskRepository;
    private final ChatMemoryRepository chatSessionRepository;

    public AgentToolServices(
            ProjectsRepository projectsRepository,
            TaskRepository taskRepository,
            ChatMemoryRepository chatSessionRepository) {
        this.projectsRepository = projectsRepository;
        this.taskRepository = taskRepository;
        this.chatSessionRepository = chatSessionRepository;
    }
    
    

    private String toProjectSlug(String name) {
        String normalized = Normalizer.normalize(name.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
        return NON_SLUG.matcher(normalized).replaceAll("-").replaceAll("(^-|-$)", "");
    }

    private ChatMemories getOrCreateSession(String sessionId) {
        if (!StringUtils.hasText(sessionId)) {
            throw new IllegalArgumentException("sessionId não pode ser vazio.");
        }
        return chatSessionRepository.findBySessionId(sessionId).orElseGet(() -> {
            ChatMemories session = new ChatMemories();
            session.setSessionId(sessionId);
            return chatSessionRepository.save(session);
        });
    }

    private Projects getLinkedProject(String sessionId) {
        
    	return  chatSessionRepository.findBySessionId(sessionId)
                .map(ChatMemories::getProject)
                .orElse(null);
    }

    @Tool("Localiza ou cria o projeto pelo nome informado e vincula-o à sessão atual. Retorna o contexto e o backlog.")
    @Transactional
    public String definirOuCarregarProjeto(
            @P("Nome escolhido para o projeto") String nomeProjeto,
            @ToolMemoryId String sessionId) {

        if (!StringUtils.hasText(nomeProjeto)) {
            return "Informe um nome válido para o projeto.";
        }

        String slug = toProjectSlug(nomeProjeto);
        if (!StringUtils.hasText(slug)) {
            return "Não foi possível gerar um identificador válido para esse nome.";
        }

        Projects project = projectsRepository.findBySlug(slug).orElseGet(() -> {
            Projects novo = new Projects();
            novo.setName(nomeProjeto.trim());
            novo.setSlug(slug);
            novo.setDescription("Projeto em fase de discovery.");
            novo.setRepositoryURL("PENDING");
            novo.setBranchName("BranchTest");
            novo.setStatus(Status.BACKLOG);
            return projectsRepository.save(novo);
        });

        ChatMemories session = getOrCreateSession(sessionId);
        session.setProject(project);
        chatSessionRepository.save(session);

        return formatProjectContext(project);
    }

    @Tool("Cria ou atualiza os metadados do projeto atualmente vinculado à sessão.")
    @Transactional
    public String criarOuAtualizarProjeto(
            @P("Dados do projeto. Use name, description, urlRepository, branchName e status.") ProjectDtoRequest request,
            @ToolMemoryId String sessionId) {

        if (request == null || !StringUtils.hasText(request.getName())) {
            return "Não foi possível salvar: o nome do projeto é obrigatório.";
        }

        ChatMemories session = getOrCreateSession(sessionId);
        Projects project = session.getProject();

        if (project == null) {
            String slug = toProjectSlug(request.getName());
            project = projectsRepository.findBySlug(slug).orElseGet(Projects::new);
            project.setSlug(slug);
            session.setProject(project);
        }

        project.setName(request.getName().trim());
        if (StringUtils.hasText(request.getDescription())) project.setDescription(request.getDescription());
        if (StringUtils.hasText(request.getUrlRepository())) project.setRepositoryURL(request.getUrlRepository());
        if (StringUtils.hasText(request.getBranchName())) project.setBranchName(request.getBranchName());
        if (request.getStatus() != null) project.setStatus(request.getStatus());

        project = projectsRepository.save(project);
        session.setProject(project);
        chatSessionRepository.save(session);

        return "Projeto salvo.\n" + formatProjectContext(project);
    }

    @Tool("Não tendo projeto vinculado a sessão, liste na conversa todos os projetos que tem registrado e pergunte se gostaria"
    		+ "dar continuidade.")
    @Transactional(readOnly = true)
    public String listarProjetosExistentes() {
    	List<Projects> projects = projectsRepository.findAll();
        if (projects.isEmpty()) return "Nenhum projeto cadastrado.";
        return projects.stream()
                .map(p -> p.getName() + " [" + p.getSlug() + "] - " + p.getStatus())
                .collect(Collectors.joining("\n"));
    }
    

    @Tool("Cria uma tarefa no backlog do projeto vinculado à sessão atual.")
    @Transactional
    public String criarTask(
            @P("Dados da tarefa: title, description, identificador opcional e priority opcional.") TaskDtoRequest request,
            @ToolMemoryId String sessionId) {

        Projects project = getLinkedProject(sessionId);
        if (project == null) return "Não há projeto vinculado a esta conversa. Defina um projeto antes de criar tarefas.";
        if (request == null || !StringUtils.hasText(request.getTitle())) return "O título da tarefa é obrigatório.";

        Tasks task = new Tasks();
        task.setTitle(request.getTitle().trim());
        task.setDescription(StringUtils.hasText(request.getDescription()) ? request.getDescription() : "Sem descrição informada.");
        task.setStatusTask(Status.BACKLOG);
        task.setProject(project);
        Tasks saved = taskRepository.save(task);
        return "Tarefa criada: " + saved.getTitle() + " | ID interno: " + saved.getId() + " | Status: " + saved.getStatusTask();
    }

    @Tool("Atualiza título, descrição ou status de uma tarefa do projeto vinculado. Informe o identificador interno da tarefa.")
    @Transactional
    public String atualizarTask(
            @P("Identificador interno da tarefa") String taskId,
            @P("Novo título; deixe vazio para manter") String title,
            @P("Nova descrição; deixe vazio para manter") String description,
            @P("Novo status permitido: BACKLOG, READY, IN_PROGRESS, TESTING, READY_FOR_REVIEW, DONE ou BLOCKED; deixe vazio para manter") String status,
            @ToolMemoryId String sessionId) {

        Projects project = getLinkedProject(sessionId);
        if (project == null) return "Não há projeto vinculado a esta conversa.";
        Tasks task = taskRepository.findByIdAndProject_Id(taskId, project.getId());
        if (task == null) return "Tarefa não encontrada no projeto atual.";

        if (StringUtils.hasText(title)) task.setTitle(title.trim());
        if (StringUtils.hasText(description)) task.setDescription(description);
        if (StringUtils.hasText(status)) {
            try {
                task.setStatusTask(Status.valueOf(status.trim().toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException ex) {
                return "Status inválido. Use: BACKLOG, READY, IN_PROGRESS, TESTING, READY_FOR_REVIEW, DONE ou BLOCKED.";
            }
        }
        taskRepository.save(task);
        return "Tarefa atualizada: " + task.getTitle() + " | " + task.getStatusTask();
    }

    @Tool("Lista as tarefas do projeto atualmente vinculado à sessão.")
    @Transactional(readOnly = true)
    public String listarTasksDoProjetoAtual(@ToolMemoryId String sessionId) {
        Projects project = getLinkedProject(sessionId);
        if (project == null) return "Não há projeto vinculado a esta conversa.";
        List<Tasks> tasks = taskRepository.findAllByProject_IdOrderByCreateAtAsc(project.getId());
        if (tasks.isEmpty()) return "O projeto " + project.getName() + " ainda não possui tarefas.";
        return tasks.stream()
                .map(t -> "- " + t.getTitle() + " | " + t.getStatusTask() + " | ID: " + t.getId()
                        + " | " + t.getDescription())
                .collect(Collectors.joining("\n"));
    }

    @Transactional
    public String deletarTask(
            @P("Identificador interno da tarefa") String taskId,
            @ToolMemoryId String sessionId) {
        Projects project = getLinkedProject(sessionId);
        if (project == null) return "Não há projeto vinculado a esta conversa.";
        long deleted = taskRepository.deleteByIdAndProject_Id(taskId, project.getId());
        return deleted > 0 ? "Tarefa excluída." : "Tarefa não encontrada no projeto atual.";
    }

    @Transactional(readOnly = true)
    public String buscarContextoPorSessionId(String sessionId) {
        return chatSessionRepository.findBySessionId(sessionId)
                .map(ChatMemories::getProject)
                .map(this::formatProjectContext)
                .orElse("NENHUM_PROJETO_VINCULADO. Conduza discovery naturalmente. Quando o usuário definir o nome do projeto, chame definirOuCarregarProjeto.");
    }
    
    @Tool("Contextualizar sessão por nome do projeto.")
    @Transactional(readOnly = true)
    public DtoRequestChatMemory contextByNameProject(    @P("Nome exato do projeto mencionado pelo usuário.") String name) {   	
    	DtoRequestChatMemory session = chatSessionRepository.findContextByProjectName(name);
    	return session;
    	
    }

    private String formatProjectContext(Projects project) {
        List<Tasks> tasks = taskRepository.findAllByProject_IdOrderByCreateAtAsc(project.getId());
        String backlog = tasks.isEmpty()
                ? "Nenhuma tarefa cadastrada."
                : tasks.stream().map(t -> "- " + t.getTitle() + " [" + t.getStatusTask() + "]")
                        .collect(Collectors.joining("\n"));
        return """
                PROJETO VINCULADO:
                Nome: %s
                Slug: %s
                Descrição: %s
                Repositório: %s
                Branch: %s
                Status: %s
                BACKLOG:
                %s
                """.formatted(project.getName(), project.getSlug(), project.getDescription(),
                project.getRepositoryURL(), project.getBranchName(), project.getStatus(), backlog);
    }
    
    @Transactional(readOnly = true)
    public String buscarContextoPorSlug(String slug) {
        if (slug == null || slug.isBlank()) {
            return "ERRO: Slug do projeto não informado.";
        }

        String slugNormalizado = slug.trim().toLowerCase();

        Projects projeto = projectsRepository.findBySlug(slugNormalizado)
                .orElse(null);

        if (projeto == null) {
            return "Projeto não encontrado para o slug: " + slugNormalizado;
        }

        List<Tasks> tasks = taskRepository.findByProjectIdOrderByCreateAtAsc(projeto.getId());

        StringBuilder sb = new StringBuilder();
        sb.append("Projeto: ").append(projeto.getName())
          .append(" | ID: ").append(projeto.getId())
          .append(" | Slug: ").append(projeto.getSlug())
          .append(" | Branch: ").append(projeto.getBranchName() != null ? projeto.getBranchName() : "N/A")
          .append(" | Repositório: ").append(projeto.getRepositoryURL() != null ? projeto.getRepositoryURL() : "PENDENTE")
          .append(" | Status: ").append(projeto.getStatus())
          .append("\n");

        if (projeto.getDescription() != null && !projeto.getDescription().isBlank()) {
            sb.append("Descrição: ").append(projeto.getDescription()).append("\n");
        }

        sb.append("Tasks cadastradas (").append(tasks.size()).append("):\n");
        if (tasks.isEmpty()) {
            sb.append("- Nenhuma task cadastrada ainda.\n");
        } else {
            for (Tasks t : tasks) {
                sb.append("- [").append(t.getStatusTask()).append("] ")
                  .append(t.getTitle())
                  .append(" (ID: ").append(t.getId()).append(")\n");
            }
        }

        return sb.toString();
    }
    
    
    
}
