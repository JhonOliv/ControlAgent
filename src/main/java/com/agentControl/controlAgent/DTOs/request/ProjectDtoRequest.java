package com.agentControl.controlAgent.DTOs.request;

import java.util.List;

import com.agentControl.controlAgent.models.Status;
import com.agentControl.controlAgent.models.Tasks;
import dev.langchain4j.model.output.structured.Description;


public class ProjectDtoRequest {
	@Description("The name of the Project")
	private String name;
	@Description("Description about project as what is the problem it solve and what is the audience that it is dedicate.")
	private String description;
	@Description("Ask to user about the Url of the repository of the github.")
	private String urlRepository;
	@Description("Set as default the branch name as BranchTest")
	private String branchName;
	@Description("Set anyone status as 'BACKLOG, READY, IN_PROGRESS, TESTING, READY_FOR_REVIEW, DONE, BLOCKED' ")
	private Status status;
	@Description("Task to complete a goal fo the project")
	private List<Tasks> task;
	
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
	public String getUrlRepository() {
		return urlRepository;
	}
	public void setUrlRepository(String urlRepository) {
		this.urlRepository = urlRepository;
	}
	
	public String getBranchName() {
		return branchName;
	}
	public void setBranchName(String branchName) {
		this.branchName = branchName;
	}
	
	public List<Tasks> getTasks() {
	    return this.task;
	}
	public void setTask(List<Tasks> task) {
		this.task = task;
	}
	public Status getStatus() {
		return status;
	}
	public void setStatus(Status status) {
		this.status = status;
	}
	
	
	

}
