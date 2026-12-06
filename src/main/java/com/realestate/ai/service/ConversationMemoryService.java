package com.realestate.ai.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.stereotype.Service;

@Service
public class ConversationMemoryService {
    private final ChatClient chatClient;

    public ConversationMemoryService(ChatClient.Builder chatClientbuilder, ChatMemory chatMemory) {
        this.chatClient = chatClientbuilder.defaultAdvisors(
                MessageChatMemoryAdvisor.builder(chatMemory).build()
        ).build();
    }

    public String chat(String conversationId, String userMessage) {
        return chatClient.prompt()
                .system("""
                        You are a professional real estate AI assistant.
                        
                                                Help customers find suitable properties.
                        
                                                Remember their previous requirements.
                        
                                                If a customer asks a follow-up question,
                                                use the previous conversation for context.
                        
                                                Never invent property details or prices.""")
                .user(userMessage)
                .advisors(advisor->advisor.param(
                        ChatMemory.CONVERSATION_ID,conversationId
                ))
                .call()
                .content();
    }
}
