package com.agentControl.controlAgent.services;

import com.agentControl.controlAgent.DTOs.request.TaskDtoRequest;
import com.agentControl.controlAgent.DTOs.response.TaskDtoResponse;

public interface InterfaceTaskService {
	
	public TaskDtoResponse createNewTask(String idProj, TaskDtoRequest request);
	public TaskDtoResponse updateTaskInfo(String idProj, TaskDtoRequest request);
	public TaskDtoResponse findTaskById(String idProj, String idTask);
	public TaskDtoResponse findAllTasks(String idProj);
	public TaskDtoResponse deleteTask(String idTask);

}
