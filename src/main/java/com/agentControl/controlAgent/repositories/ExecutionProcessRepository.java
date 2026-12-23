package com.agentControl.controlAgent.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.agentControl.controlAgent.models.ExecutionProcess;

public interface ExecutionProcessRepository extends JpaRepository<ExecutionProcess, String>{

	List<ExecutionProcess> findTop5ByTaskIdOrderByIdExecProcDesc(String taskId);
}
