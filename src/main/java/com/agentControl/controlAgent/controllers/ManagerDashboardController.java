package com.agentControl.controlAgent.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.agentControl.controlAgent.DTOs.response.MessageRequestDto;
import com.agentControl.controlAgent.services.AgentServices;
import com.agentControl.controlAgent.services.AgentToolServices;
import dev.langchain4j.service.Result;
import org.springframework.web.bind.annotation.RequestBody;

@RestController
@RequestMapping("api/v1")
public class ManagerDashboardController {

    private final AgentServices agentServices;
    private final AgentToolServices agentToolServices;

    public ManagerDashboardController(AgentServices agentServices, AgentToolServices agentToolServices) {
        this.agentServices = agentServices;
        this.agentToolServices = agentToolServices;
    }

    @PostMapping("/createProject")
    public ResponseEntity<String> askAgent(@RequestBody MessageRequestDto request) {
    	if (request == null || request.userMsg() == null || request.userMsg().isBlank()) {
    	    return ResponseEntity.badRequest()
    	            .body("A mensagem do usuário é obrigatória.");
    	}

    	
        String contextoProjeto = agentToolServices.buscarContextoPorSessionId(request.sessionId());
        Result<String> result = agentServices.handleMensage(request.sessionId(), contextoProjeto, request.userMsg());

        return ResponseEntity.ok()
                .header("X-Session-Id", request.sessionId())
                .body(result.content());
    }
}
