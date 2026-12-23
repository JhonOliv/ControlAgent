package com.agentControl.controlAgent.services;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.agentControl.controlAgent.models.AgentType;
import com.agentControl.controlAgent.models.ChatMemories;
import com.agentControl.controlAgent.models.ConversationSession;
import com.agentControl.controlAgent.models.Projects;
import com.agentControl.controlAgent.models.Status;
import com.agentControl.controlAgent.repositories.ChatMemoryRepository;
import com.agentControl.controlAgent.repositories.ConversarionSessionRepository;

@Service
public class ConversationSessionServiceFactory implements ConversationSessionService {
	
	private ConversarionSessionRepository repoConversation;
	private final ChatMemoryRepository repoChatMemory;
	
	public ConversationSessionServiceFactory(ConversarionSessionRepository repoConversation, ChatMemoryRepository repoChatMemory) {
		this.repoConversation = repoConversation;
		this.repoChatMemory = repoChatMemory;
	}

	@Override
	@Transactional
	public ChatMemories createConversationSessionActive(String message, AgentType type) {

	    if (message == null || message.isBlank()) {
	        throw new IllegalArgumentException("A mensagem não pode ser vazia.");
	    }
	   Optional<ConversationSession> activeSession =
	            repoConversation.findByStatusAndAgentType(
	                    Status.ACTIVE,
	                    type);

	    if (activeSession.isPresent()) {
	        return activeSession.get().getSessionId();
	    }

	    ChatMemories memory = new ChatMemories();
	    memory.setMessage("[]");
	    repoChatMemory.save(memory);

	    ConversationSession session = new ConversationSession();
	    session.setStatus(Status.ACTIVE);
	    session.setAgentType(type);
	    session.setSessionId(memory);

	    return repoConversation.save(session).getSessionId();
	}
	
	

	@Override
	public String getSessionActive(Projects idProj) {
		// TODO Auto-generated method stub
		
		return null;
	}

	@Override
	public ConversationSession finallyConversationProject(LocalDateTime date) {
		// TODO Auto-generated method stub
		return null;
	}

}
