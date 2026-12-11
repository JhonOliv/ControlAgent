package com.agentControl.controlAgent.repositories;

import org.springframework.data.jpa.repository.JpaRepository;

import com.agentControl.controlAgent.models.ChatMemories;

public interface ChatMemoryRepository extends JpaRepository<ChatMemories, String>{

}
