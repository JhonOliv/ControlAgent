package com.agentControl.controlAgent.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.agentControl.controlAgent.models.AgentExecution;

public interface AgentExecutionRepository extends JpaRepository<AgentExecution, String>{
	Optional<AgentExecution> findFirstByProjectIdAndTaskId(String projectId, String taskId);
}
