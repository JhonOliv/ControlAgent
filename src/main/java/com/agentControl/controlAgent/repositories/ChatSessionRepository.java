package com.agentControl.controlAgent.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.agentControl.controlAgent.models.ChatSession;

public interface ChatSessionRepository extends JpaRepository<ChatSession, Long>{
	
	Optional<ChatSession> findBySessionId(String sessionId);
}
