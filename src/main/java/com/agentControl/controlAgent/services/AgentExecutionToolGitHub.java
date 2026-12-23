package com.agentControl.controlAgent.services;

public interface AgentExecutionToolGitHub {

    // 1. Backlog e Entidade de Execução
    String buscarProximaTask(String sessionId);
    String iniciarTaskGitHub(String sessionId, String taskId);
    String concluirTaskParaRevisao(String sessionId, String taskId, String resumo, String contratoOuEvidencia, String linkValidacao);
    String registrarBloqueioTask(String sessionId, String taskId, String motivo);

    // 2. Workspace Isolado
    String listarArquivos(String sessionId, String subDir);
    String lerArquivo(String sessionId, String relativePath);
    String escreverArquivo(String sessionId, String relativePath, String content);

    // 3. Terminal Controlado
    String executarComando(String sessionId, String comando);

    // 4. Banco de dados isolado e configuração
    String provisionarBancoEConfiguracao(String sessionId);

    // 5. Gerenciamento de Repositório Git / GitHub
    String criarRepositorioNaOrganizacao(String sessionId, String taskId, String descricao, boolean privado);
    String verificarStatusRepositorio(String sessionId);
    String gerenciarBranch(String sessionId, String nomeBranch, boolean criarNova);
    String publicarAlteracoesGit(String sessionId, String taskId, String branch, String mensagemCommit);
}
