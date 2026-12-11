package com.agentControl.controlAgent.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

@Entity(name = "tab_executionProcess")
public class ExecutionProcess {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private String idExecProc;
	
	@JoinColumn(nullable = false)
	@ManyToOne
	private AgentExecution agent;
	@JoinColumn(nullable = false)
	@ManyToOne
	private Projects project;
	@JoinColumn(nullable = false)
	@ManyToOne
	private Tasks task;
	@Column(length = 255, nullable = false)
	private String logExcution;
	
	public AgentExecution getAgent() {
		return agent;
	}
	public void setAgent(AgentExecution agent) {
		this.agent = agent;
	}
	public Projects getProject() {
		return project;
	}
	public void setProject(Projects project) {
		this.project = project;
	}
	public Tasks getTask() {
		return task;
	}
	public void setTask(Tasks task) {
		this.task = task;
	}
	public String getLogExcution() {
		return logExcution;
	}
	public void setLogExcution(String logExcution) {
		this.logExcution = logExcution;
	}
	
	
}
