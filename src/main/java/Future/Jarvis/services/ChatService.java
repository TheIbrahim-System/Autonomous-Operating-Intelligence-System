package Future.Jarvis.services;

import Future.Jarvis.dtos.AppEventDTO;
import Future.Jarvis.memory.MemoryService;
import Future.Jarvis.memory.MemoryType;
import Future.Jarvis.websocket.CognitiveEventWebSocketHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChatService {

    private final MemoryService memoryService;
    private final CognitiveEventWebSocketHandler webSocketHandler; // Inject WebSocket handler to send responses

    public void handleUserChatMessage(Long userId, String messageContent) {
        log.info("ChatService received message from user {}: {}", userId, messageContent);

        // 1. Store user message in short-term memory
        memoryService.addUserInput(String.valueOf(userId), messageContent);

        // 2. Simulate AI thinking/processing
        sendThinkingStatus(userId);

        // 3. Generate a simulated AI response (TODO: Integrate with actual AI/Cognition pipeline)
        String aiResponseContent = generateSimulatedAIResponse(messageContent);

        // 4. Store AI response in short-term memory
        memoryService.addAgentOutput(String.valueOf(userId), aiResponseContent);

        // 5. Send AI response back to the user via WebSocket
        sendAIResponseMessage(userId, aiResponseContent);
    }

    private void sendThinkingStatus(Long userId) {
        AppEventDTO thinkingEvent = AppEventDTO.builder()
                .id(UUID.randomUUID().toString())
                .type("ai_thinking") // Frontend expects this type
                .timestamp(Instant.now().toString())
                .source("chat-service")
                .userId(String.valueOf(userId))
                .payload(Map.of("status", "thinking"))
                .build();
        webSocketHandler.sendGenericEventToUser(userId, thinkingEvent);
    }

    private void sendAIResponseMessage(Long userId, String responseContent) {
        AppEventDTO chatMessageEvent = AppEventDTO.builder()
                .id(UUID.randomUUID().toString())
                .type("chat_message") // Frontend expects this type
                .timestamp(Instant.now().toString())
                .source("chat-service")
                .userId(String.valueOf(userId))
                .payload(Map.of(
                        "id", UUID.randomUUID().toString(), // Unique ID for the message
                        "sender", "ai",
                        "content", responseContent,
                        "timestamp", Instant.now().toString()
                ))
                .build();
        webSocketHandler.sendGenericEventToUser(userId, chatMessageEvent);
    }

    private String generateSimulatedAIResponse(String userMessage) {
        // Very basic simulated response based on keywords
        if (userMessage.toLowerCase().contains("hello") || userMessage.toLowerCase().contains("hi")) {
            return "Hello there! How can I assist you today?";
        } else if (userMessage.toLowerCase().contains("how are you")) {
            return "As an AI, I don't have feelings, but I'm operating optimally. How about you?";
        } else if (userMessage.toLowerCase().contains("memory")) {
            return "My memory systems are designed for persistent intelligence, including short-term, long-term, and semantic memory. What would you like to know about them?";
        } else if (userMessage.toLowerCase().contains("agent")) {
            return "I utilize a multi-agent orchestration system to break down and execute complex tasks. Each agent has specialized capabilities.";
        } else if (userMessage.toLowerCase().contains("help")) {
            return "I am JARVIS, your Cognitive Operating Platform. I can help you manage tasks, access information, and interact with various AI systems. What specific help do you need?";
        } else if (userMessage.toLowerCase().contains("what can you do")) {
            return "I can assist with cognitive tasks, orchestrate agents, manage memory, visualize world models, provide observability, and ensure safety governance. What task do you have in mind?";
        }
        return "I am processing your request. Please provide more details or ask another question.";
    }
}
