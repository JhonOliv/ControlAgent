package com.agentControl.controlAgent.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.agentControl.controlAgent.DTOs.request.ProjectDtoRequest;
import com.agentControl.controlAgent.DTOs.request.TaskDtoRequest;
import com.agentControl.controlAgent.DTOs.response.ProjectDtoResponse;
import com.agentControl.controlAgent.DTOs.response.TaskDtoResponse;
import com.agentControl.controlAgent.models.Projects;
import com.agentControl.controlAgent.repositories.ProjectsRepository;
import com.agentControl.controlAgent.repositories.TaskRepository;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

@Component
public class AgentToolServices implements InterfaceProjectService, InterfaceTaskService{
	
	@Autowired
	private ProjectsRepository repoProject;
	@Autowired
	private TaskRepository repoTask;
	
	@Override
	public TaskDtoResponse createNewTask(String idProj, TaskDtoRequest request) {
		// TODO Auto-generated method stub
		return null;
	}
	@Override
	public TaskDtoResponse updateTaskInfo(String idProj, TaskDtoRequest request) {
		// TODO Auto-generated method stub
		return null;
	}
	@Override
	public TaskDtoResponse findTaskById(String idProj, String idTask) {
		// TODO Auto-generated method stub
		return null;
	}
	@Override
	public TaskDtoResponse findAllTasks(String idProj) {
		// TODO Auto-generated method stub
		return null;
	}
	@Override
	public TaskDtoResponse deleteTask(String idTask) {
		// TODO Auto-generated method stub
		return null;
	}
	
	@Tool("Creates a new software project in the database")
	public ProjectDtoResponse createNewProject(@P("Complete information required to create the project") ProjectDtoRequest request) {
		// TODO Auto-generated method stub
		System.out.print("Criando um novo projeto");
		Projects project = new Projects();
		
		project.setName(request.getName());
		project.setDescription(request.getDescription());
		project.setTask(request.getTasks());
		project.setRepositoryURL(request.getUrlRepository());
		project.setBranchName(request.getBranchName());
		project.setStatus(request.getStatus());
		
		repoProject.save(project);
	
		return new ProjectDtoResponse(request.getName(), request.getDescription());
	}
	@Override
	public ProjectDtoResponse updateProjectinfo(ProjectDtoRequest request) {
		// TODO Auto-generated method stub
		return null;
	}
	@Override
	public ProjectDtoResponse findByIdProject(String id) {
		// TODO Auto-generated method stub
		return null;
	}
	@Override
	public ProjectDtoResponse findaalProject() {
		// TODO Auto-generated method stub
		return null;
	}
	@Override
	public ProjectDtoResponse deleteProject(String id) {
		// TODO Auto-generated method stub
		return null;
	}
	
	
	
}
