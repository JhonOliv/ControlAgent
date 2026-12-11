package com.agentControl.controlAgent.configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.agentControl.controlAgent.services.AgentServices;
import com.agentControl.controlAgent.services.AgentToolServices;
import com.agentControl.controlAgent.services.PostgreChatMemory;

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
	public AgentServices agent(ChatModel model, AgentToolServices tools) {
		
		return AiServices.builder(AgentServices.class)
				.chatModel(model)
				.tools(tools)
				.toolArgumentsErrorHandler(ToolArgumentsErrorHandler.sendExceptionMessageToLlm())
		        .toolExecutionErrorHandler(ToolExecutionErrorHandler.failInvocationUnlessVisibleToLlm())
				.build();
	}
	
	@Bean
	public ChatMemoryProvider chatMemoryProvider(PostgreChatMemory store) {
	    return memoryId -> MessageWindowChatMemory.builder()
	            .id(memoryId)
	            .maxMessages(20)
	            .chatMemoryStore(store)
	            .build();
	}
	
}
