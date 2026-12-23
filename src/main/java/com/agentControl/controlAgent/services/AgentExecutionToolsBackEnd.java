package com.agentControl.controlAgent.services;

public interface AgentExecutionToolsBackEnd  {

    String buscarProximaTaskBackend(String sessionId);
    String iniciarTask(String sessionId, String taskId);
    String concluirTaskParaRevisao(
            String sessionId,
            String taskId,
            String resumo,
            String contratoOuEvidencia,
            String linkValidacao
    );
    String registrarBloqueioTask(String sessionId, String taskId, String motivo);
    String listarArquivos(String sessionId, String subDir);
    String lerArquivo(String sessionId, String relativePath);
    String escreverArquivo(String sessionId, String relativePath, String content);
    String executarComando(String sessionId, String comando);
}