package com.agentControl.controlAgent.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.agentControl.controlAgent.models.ChatMemories;
import com.agentControl.controlAgent.models.ChatSession;

public interface ChatMemoryRepository extends JpaRepository<ChatMemories, String>{
	
	Optional<ChatMemories> findBySessionId(String sessionId);
}
