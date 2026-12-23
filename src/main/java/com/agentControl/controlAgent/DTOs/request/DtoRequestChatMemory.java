package com.agentControl.controlAgent.DTOs.request;

public class DtoRequestChatMemory {
	
	public DtoRequestChatMemory(String session_id, String name) {
		this.session_id = session_id;
		this.name = name;
	}
	
	private String session_id;
	private String name;
	
	public String getSession_id() {
		return session_id;
	}
	public void setSession_id(String session_id) {
		this.session_id = session_id;
	}
	public String getName() {
		return name;
	}
	public void setName(String name) {
		this.name = name;
	}
	
	
}
