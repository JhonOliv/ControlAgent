package com.agentControl.controlAgent.DTOs.response;

public class ProjectDtoResponse {
	
	private String name;
	private String description;
	
	public ProjectDtoResponse(String name, String description) {
		// TODO Auto-generated constructor stub
		setName(name);
		setDescription(description);
	}
	
	public String getName() {
		return name;
	}
	public void setName(String name) {
		this.name = name;
	}
	public String getDescription() {
		return description;
	}
	public void setDescription(String description) {
		this.description = description;
	}
	

}
