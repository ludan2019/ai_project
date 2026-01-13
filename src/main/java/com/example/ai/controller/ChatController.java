package com.example.ai.controller;

import com.example.ai.model.ChatResponse;
import com.example.ai.service.ChatService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

/**
 * REST controller for chat interactions
 */
@RestController
@RequestMapping("/api/chat")
public class ChatController {
    
    private final ChatService chatService;
    
    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }
    
    /**
     * Simple GET endpoint for testing
     * @param message query parameter message
     * @return AI response as plain text
     */
    @GetMapping
    public ResponseEntity<String> chatSimple(@RequestParam String message) {
        if (message == null || message.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Message is required");
        }
        
        String aiResponse = chatService.chat(message);
        return ResponseEntity.ok(aiResponse);
    }

    /**
     * Multi-turn chat endpoint with conversation memory
     * @param conversationId unique ID to track conversation (e.g., user session ID)
     * @param message user message
     * @return AI response with conversation context
     */
    @GetMapping("/multi")
    public ResponseEntity<String> chatMulti(
            @RequestParam String conversationId,
            @RequestParam String message) {
        if (message == null || message.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Message is required");
        }
        if (conversationId == null || conversationId.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Conversation ID is required");
        }

        ChatClient client = chatService.getClientForSession(conversationId);
        System.out.println("本次 client hashCode = " + System.identityHashCode(client));
        String aiResponse = client.prompt()
                .system("""
                        你是一个聪明、风趣的Java AI助手，
                        回答要简洁、有帮助、带一点幽默。
                        你可以记住之前的对话内容。
                        """)
                .user(message)
                .call()
                .content();
        
        return ResponseEntity.ok(aiResponse);
    }
    
    /**
     * Health check endpoint
     * @return status message
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Chat service is running with model: " + chatService.getModelInfo());
    }

    @GetMapping(value = "/chat-stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> chatStream(
            @RequestParam String message,
            @RequestParam String conversationId) {

        ChatClient client = chatService.getClientForSession(conversationId);

        return client.prompt()
                .system("""
                        你是一个聪明、风趣的Java AI助手，
                        回答要简洁、有帮助、带一点幽默。
                        你可以记住之前的对话内容。
                        """)
                .user(message)
                .stream()
                .content();
    }


}
