package com.agentControl.controlAgent.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.agentControl.controlAgent.DTOs.response.MessageRequestDto;
import com.agentControl.controlAgent.models.ChatMemories;
import com.agentControl.controlAgent.services.AgentServices;
import com.agentControl.controlAgent.services.AgentToolServices;
import com.agentControl.controlAgent.services.ConversationSessionServiceFactory;
import com.agentControl.controlAgent.services.DevBackendAgent;

import dev.langchain4j.service.Result;
import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.RequestBody;

@RestController
@RequestMapping("api/v1")
public class ManagerDashboardController {

    private final AgentServices agentServices;
    private final AgentToolServices agentToolServices;
    private final ConversationSessionServiceFactory conversationService;
    
    private final DevBackendAgent devBackendAgent;

    public ManagerDashboardController(AgentServices agentServices,
    		AgentToolServices agentToolServices,
    		ConversationSessionServiceFactory conversationService,
    		DevBackendAgent devBackendAgent) {    
    	this.agentServices = agentServices;
        this.agentToolServices = agentToolServices;
        this.conversationService = conversationService;
        this.devBackendAgent = devBackendAgent;
    }

    @PostMapping("/startConversation")
    public ResponseEntity<String> askAgent(@RequestBody @Valid MessageRequestDto request ) {
    	
    	ChatMemories session  = conversationService.createConversationSessionActive(request.userMsg(), request.AgentType());
        String contextoProjeto = agentToolServices.buscarContextoPorSessionId(session.getSessionId());    
        
        Result<String> result = agentServices.handleMensage(session.getSessionId(), contextoProjeto, request.userMsg());

        return ResponseEntity.ok()
                .header("X-Session-Id", session.getSessionId())
                .body(result.content());
    }
    
    @PostMapping("/api/dev-backend/{slug}/executar")
    public ResponseEntity<String> executarBackend(
            @PathVariable String slug,
            @RequestBody MessageRequestDto request) {

        ChatMemories session = conversationService.createConversationSessionActive(
                request.userMsg(),
                request.AgentType()
        );
        
        String sessionId = session.getSessionId();

        String contextoProjeto = agentToolServices.buscarContextoPorSlug(slug);
  
        Result<String> result = devBackendAgent.executarDemanda(
                sessionId,
                contextoProjeto,
                request.userMsg()
        );

        return ResponseEntity.ok()
                .header("X-Session-Id", sessionId)
                .body(result.content());
    }
  
}
