package com.agentControl.controlAgent.services;

import com.agentControl.controlAgent.DTOs.response.ProjectDtoResponse;
import com.agentControl.controlAgent.DTOs.request.ProjectDtoRequest;

public interface InterfaceProjectService {
	
	
	public ProjectDtoResponse createNewProject( ProjectDtoRequest request);
	public ProjectDtoResponse updateProjectinfo(ProjectDtoRequest request);
	public ProjectDtoResponse findByIdProject(String id);
	public ProjectDtoResponse findaalProject();
	public ProjectDtoResponse deleteProject(String id);

}
