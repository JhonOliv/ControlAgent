package com.agentControl.controlAgent.repositories;


import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.agentControl.controlAgent.models.ChatMemories;
import com.agentControl.controlAgent.DTOs.request.DtoRequestChatMemory;

public interface ChatMemoryRepository extends JpaRepository<ChatMemories, String>{
	
	Optional<ChatMemories> findBySessionId(String sessionId);
	
	@Query(value = """
		    SELECT
		        chat.session_id AS sessionId,
		        project.name AS projectName
		    FROM chat_memory AS chat
		    INNER JOIN tab_project AS project
		        ON chat.project_id = project.id
		    WHERE LOWER(project.name) = LOWER(:name)
		    """, nativeQuery = true)
		DtoRequestChatMemory findContextByProjectName(
		        @Param("name") String name
		);
	
}
