package com.example.ai.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Chat service for handling AI conversations
 */
@Service
public class ChatService {

    private final ChatClient baseClient;

    private final Map<String, ChatMemory> memories = new ConcurrentHashMap<>();

    ChatMemory getMemoryForConversation(String conversationId) {
        return memories.computeIfAbsent(conversationId, id ->
                MessageWindowChatMemory.builder()
                        .chatMemoryRepository(new InMemoryChatMemoryRepository())
                        .maxMessages(10)
                        .build()
        );
    }

    public ChatClient getClientForSession(String conversationId) {
        ChatMemory memory = memories.computeIfAbsent(conversationId, id ->
                MessageWindowChatMemory.builder()
                        .chatMemoryRepository(new InMemoryChatMemoryRepository())
                        .maxMessages(10)
                        .build()
        );
        System.out.println("本次 memory hashCode = " + System.identityHashCode(memory));
        return baseClient.mutate()
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(memory).build())
                .build();
    }

    public ChatService(ChatClient baseClient) {
        this.baseClient = baseClient;
    }
    
    /**
     * Send a message and get AI response (single turn, no memory)
     * @param message user message
     * @return AI response text
     */
    public String chat(String message) {
        ChatClient singleChatClient = baseClient.mutate().build();
        return singleChatClient.prompt()
                .system("""
                        你是一个聪明、风趣的Java AI助手，
                        回答要简洁、有帮助、带一点幽默。
                        """)
                .user(message)
                .call()
                .content();
    }

    /**
     * Send a message and get AI response with conversation memory
     * @param conversationId unique ID to track conversation session
     * @param message user message
     * @return AI response text
     */
    public String chatWithMemory(String conversationId, String message) {
        ChatMemory memoryForConversation = getMemoryForConversation(conversationId);
        MessageChatMemoryAdvisor build = MessageChatMemoryAdvisor.builder(memoryForConversation).build();
        ChatClient multiChatClient = baseClient.mutate().defaultAdvisors(build).build();
        return multiChatClient.prompt()
                .system("""
                        你是一个聪明、风趣的Java AI助手，
                        回答要简洁、有帮助、带一点幽默。
                        你可以记住之前的对话内容。
                        """)
                .user(message)
                .call()
                .content();
    }
    
    /**
     * Get the model information
     * @return model name
     */
    public String getModelInfo() {
        return "deepseek-chat";
    }
}
