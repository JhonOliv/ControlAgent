package com.agentControl.controlAgent.controllers;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.agentControl.controlAgent.DTOs.response.MessageRequestDto;
import com.agentControl.controlAgent.services.AgentServices;

import dev.langchain4j.service.Result;
import org.springframework.web.bind.annotation.RequestBody;
@RestController
@RequestMapping("api/v1")
public class ManagerDashboardController {
	
	
	private AgentServices agentServices;
	
	public ManagerDashboardController(AgentServices agentServices) {
		// TODO Auto-generated constructor stub
		this.agentServices = agentServices;
	}
	
	@PostMapping("/createProject")
	public ResponseEntity<String> askAgent(@RequestBody MessageRequestDto request ){
		System.out.print("Prompt: " + request.userMsg());
		
		String sessionId = (request.sessionId() != null && !request.sessionId().isBlank())
	            ? request.sessionId()
	            : "teste-postman-01";
		
	    Result<String> result = agentServices.handleMensage(sessionId, request.userMsg());

	    return ResponseEntity.ok(result.content());

	}

}
