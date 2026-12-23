package com.agentControl.controlAgent.models;

import java.time.LocalDateTime;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "conversation_session")
public class ConversationSession {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID )
    private String id;
    
    @OneToOne(cascade = CascadeType.PERSIST)
    @JoinColumn(name = "sessionId", unique = true)
    private ChatMemories sessionId;

    @Enumerated(EnumType.STRING)
    private AgentType agentType;

    @Enumerated(EnumType.STRING)
    private Status status;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
    @Column(nullable = false)
    private LocalDateTime lastActivityAt;
    @Column
    private LocalDateTime closedAt;
    
    @PrePersist
    public void createOn() {
    	LocalDateTime now = LocalDateTime.now();
    	createdAt = now;
    	lastActivityAt = now;
    }
    
    @PreUpdate
    public void onUpdate() {
    	lastActivityAt = LocalDateTime.now();
    }

    
	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public ChatMemories getSessionId() {
		return sessionId;
	}

	public void setSessionId(ChatMemories sessionId) {
		this.sessionId = sessionId;
	}

	public AgentType getAgentType() {
		return agentType;
	}

	public void setAgentType(AgentType agentType) {
		this.agentType = agentType;
	}

	public Status getStatus() {
		return status;
	}

	public void setStatus(Status status) {
		this.status = status;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public LocalDateTime getLastActivityAt() {
		return lastActivityAt;
	}


	public LocalDateTime getClosedAt() {
		return closedAt;
	}

	public void setClosedAt(LocalDateTime closedAt) {
		this.closedAt = closedAt;
	}

    
    
}
