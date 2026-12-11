package com.agentControl.controlAgent.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "chat_memory")
public class ChatMemories {

    @Id
    private String sessionId;

    @Column(columnDefinition = "TEXT")
    private String message;

	public String getSessionId() {
		return sessionId;
	}

	public void setSessionId(String sessionId) {
		this.sessionId = sessionId;
	}

	public String getMessage() {
		return message;
	}

	public void setMessage(String message) {
		this.message = message;
	}

	

    // Construtor vazio, getters e setters (getSessionId, setSessionId, getMessage, setMessage)
}
