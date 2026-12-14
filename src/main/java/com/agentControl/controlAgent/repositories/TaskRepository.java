package com.agentControl.controlAgent.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.agentControl.controlAgent.models.Tasks;

public interface TaskRepository extends JpaRepository<Tasks, String> {

	List<Tasks> findAllByProject_IdOrderByCreateAtAsc(String projectId);

	Optional<Tasks> findByIdAndProject_Id(String taskId, String projectId);

	long deleteByIdAndProject_Id(String taskId, String projectId);

}
