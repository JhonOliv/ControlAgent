package com.agentControl.controlAgent.services;


import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import jakarta.transaction.Transactional;

import org.springframework.stereotype.Component;

import com.agentControl.controlAgent.models.ChatMemories;
import com.agentControl.controlAgent.repositories.ChatMemoryRepository;

import java.util.List;
import static dev.langchain4j.data.message.ChatMessageDeserializer.messagesFromJson;
import static dev.langchain4j.data.message.ChatMessageSerializer.messagesToJson;

@Component
public class PostgreChatMemory implements ChatMemoryStore {

    private final ChatMemoryRepository repository; // Seu JpaRepository normal

    public PostgreChatMemory(ChatMemoryRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<ChatMessage> getMessages(Object memoryId) {
        return repository.findById(memoryId.toString())
                .map(entity -> messagesFromJson(entity.getMessage()))
                .orElse(List.of());
    }

    @Override
    @Transactional
    public void updateMessages(Object memoryId, List<ChatMessage> messages) {
        String json = messagesToJson(messages);
        String sessionId = memoryId.toString();

        ChatMemories entity = repository.findById(sessionId)
                .orElse(new ChatMemories());
        
        entity.setSessionId(sessionId);
        entity.setMessage(json);

        repository.save(entity);
    }

    @Override
    @Transactional
    public void deleteMessages(Object memoryId) {
        String sessionId = memoryId.toString();
        if (repository.existsById(sessionId)) {
            repository.deleteById(sessionId);
        }
    }}