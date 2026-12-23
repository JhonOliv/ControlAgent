package com.agentControl.controlAgent.repositories;


import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.agentControl.controlAgent.models.AgentType;
import com.agentControl.controlAgent.models.ConversationSession;
import com.agentControl.controlAgent.models.Status;

public interface ConversarionSessionRepository extends JpaRepository<ConversationSession, String> {
	
	Optional<ConversationSession> findByStatusAndAgentType(
		    Status status,
		    AgentType agentType
		);

}
