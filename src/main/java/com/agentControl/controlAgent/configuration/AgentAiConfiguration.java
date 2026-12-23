package com.agentControl.controlAgent.configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import com.agentControl.controlAgent.services.AgentServices;
import com.agentControl.controlAgent.services.AgentToolServices;
import com.agentControl.controlAgent.services.DevBackendAgent;
import com.agentControl.controlAgent.services.DevBackendToolServices;
import com.agentControl.controlAgent.services.PostgreChatMemory;

import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.tool.ToolArgumentsErrorHandler;
import dev.langchain4j.service.tool.ToolExecutionErrorHandler;

@Configuration
public class AgentAiConfiguration {

	@Value("${GEMINI_API_KEY}")
	private String gemini_api_key;
	@Value("${GEMINI_MODEL}")
	private String gemini_model;
	
	@Bean
	public GoogleAiGeminiChatModel googleAiGeminiChatModel() {
		return GoogleAiGeminiChatModel.builder()
			    .apiKey(gemini_api_key)
			    .modelName(gemini_model)
			    .returnThinking(true)      
	            .sendThinking(true)
			    .build();
	}
	
	
	@Bean
	@Primary
	public AgentServices agent(ChatModel model, AgentToolServices tools,
ChatMemoryProvider chatMemoryProvider) {
		
		return AiServices.builder(AgentServices.class)
				.chatModel(model)
				.tools(tools)
				.chatMemoryProvider(chatMemoryProvider)
				.toolArgumentsErrorHandler(ToolArgumentsErrorHandler.sendExceptionMessageToLlm())
		        .toolExecutionErrorHandler(ToolExecutionErrorHandler.failInvocationUnlessVisibleToLlm())
				.build();
	}
	
	@Bean
	public DevBackendAgent devBackendAgent(
	        
	        ChatMemoryProvider chatMemoryProvider,
	        DevBackendToolServices devBackendToolServices) {

	    ChatModel backendModel = GoogleAiGeminiChatModel.builder()
	            .apiKey(gemini_api_key)
	            .modelName(gemini_model) // ou o mesmo modelo que você usa no PO-Chris
	            .temperature(0.1) // mais baixo que o PO para ser mais preciso no código
	            .returnThinking(true)
	            .sendThinking(true)
	            .logRequestsAndResponses(true)
	            .build();

	    return AiServices.builder(DevBackendAgent.class)
	            .chatModel(backendModel)
	            .chatMemoryProvider(chatMemoryProvider)
	            .tools(devBackendToolServices) // <-- aqui vão só as tools de backend/workspace/terminal
	            .build();
	}
	
	@Bean
	public ChatMemoryProvider chatMemoryProvider(PostgreChatMemory store) {
	    return memoryId -> MessageWindowChatMemory.builder()
	            .id(memoryId)
	            .maxMessages(100)
	            .chatMemoryStore(store)
	            .build();
	}
	
}
