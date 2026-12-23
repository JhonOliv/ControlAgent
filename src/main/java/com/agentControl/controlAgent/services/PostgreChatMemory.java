package com.agentControl.controlAgent.services;


import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ChatMessageSerializer;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import jakarta.transaction.Transactional;

import org.springframework.stereotype.Component;

import com.agentControl.controlAgent.models.ChatMemories;
import com.agentControl.controlAgent.repositories.ChatMemoryRepository;

import java.util.ArrayList;
import java.util.List;
import static dev.langchain4j.data.message.ChatMessageDeserializer.messagesFromJson;

@Component
public class PostgreChatMemory implements ChatMemoryStore {

    private final ChatMemoryRepository repository; 

    public PostgreChatMemory(ChatMemoryRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public List<ChatMessage> getMessages(Object memoryId) {
        List<ChatMessage> messages = repository.findBySessionId(memoryId.toString())
                .map(entity -> {
                    if (entity.getMessage() == null || entity.getMessage().isBlank()) {
                        return new ArrayList<ChatMessage>();
                    }
                    return new ArrayList<>(messagesFromJson(entity.getMessage()));
                })
                .orElseGet(ArrayList::new);

        if (messages.isEmpty()) {
            return messages;
        }

        // 1. Preserva a SystemMessage se estiver na primeira posição
        ChatMessage systemMessage = null;
        if (messages.get(0) instanceof SystemMessage) {
            systemMessage = messages.remove(0);
        }

     // Só remove mensagens iniciais órfãs se houver alguma UserMessage na lista
        int firstUserIndex = -1;
        for (int i = 0; i < messages.size(); i++) {
            if (messages.get(i) instanceof UserMessage) {
                firstUserIndex = i;
                break;
            }
        }if (firstUserIndex > 0) {
            messages = new ArrayList<>(messages.subList(firstUserIndex, messages.size()));
        }

        // 3. Recoloca a SystemMessage no início, se existir
        if (systemMessage != null) {
            messages.add(0, systemMessage);
        }

        return messages;
    }

    @Override
    @Transactional
    public void updateMessages(Object memoryId, List<ChatMessage> messages) {
        String sessionId = memoryId.toString();
        String json = ChatMessageSerializer.messagesToJson(messages);

        ChatMemories memory = repository.findById(sessionId)
                .orElseGet(() -> {
                    ChatMemories nova = new ChatMemories();
                    return nova;
                });

        memory.setMessage(json);
        repository.save(memory);
    }

    @Override
    @Transactional
    public void deleteMessages(Object memoryId) {
        String sessionId = memoryId.toString();
        if (repository.existsById(sessionId)) {
            repository.deleteById(sessionId);
        }
    }}