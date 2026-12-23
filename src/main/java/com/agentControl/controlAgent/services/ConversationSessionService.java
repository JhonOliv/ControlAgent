package com.agentControl.controlAgent.services;

import java.time.LocalDateTime;

import com.agentControl.controlAgent.models.AgentType;
import com.agentControl.controlAgent.models.ChatMemories;
import com.agentControl.controlAgent.models.ConversationSession;
import com.agentControl.controlAgent.models.Projects;

public interface ConversationSessionService {
	
	public ChatMemories createConversationSessionActive(String mensage, AgentType type);
	public String getSessionActive(Projects idProject);
	public ConversationSession finallyConversationProject(LocalDateTime date);

}
