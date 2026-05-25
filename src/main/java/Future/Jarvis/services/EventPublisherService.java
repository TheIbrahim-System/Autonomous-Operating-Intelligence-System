package Future.Jarvis.services;

import Future.Jarvis.dtos.AppEventDTO;
import Future.Jarvis.entities.CognitiveEvent;
import Future.Jarvis.memory.Memory;
import Future.Jarvis.websocket.CognitiveEventWebSocketHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class EventPublisherService {

    private final CognitiveEventWebSocketHandler webSocketHandler;
    private final ObjectMapper objectMapper; // Inject ObjectMapper for payload serialization

    // Method to publish a generic AppEventDTO
    public void publishEvent(AppEventDTO event) {
        try {
            // The webSocketHandler's broadcast method currently expects a Long userId and CognitiveEvent
            // This needs to be adapted. For now, we'll call a new generic send method.
            webSocketHandler.sendGenericEventToUser(Long.valueOf(event.userId()), event);
        } catch (Exception e) {
            log.error("Failed to publish generic event to WebSocket for user {}: {}", event.userId(), e.getMessage());
        }
    }

    // --- Specific event publishing methods ---

    public void publishCognitionEvent(Long userId, CognitiveEvent event) {
        AppEventDTO appEvent = AppEventDTO.builder()
                .id(UUID.randomUUID().toString())
                .type("COGNITION_EVENT")
                .timestamp(Instant.now().toString())
                .source("cognition-engine")
                .userId(String.valueOf(userId))
                .payload(webSocketHandler.eventToMap(event)) // Reuse existing conversion for CognitiveEvent
                .build();
        publishEvent(appEvent);
    }

    public void publishMemoryEvent(String userId, Memory memory, String action) {
        AppEventDTO appEvent = AppEventDTO.builder()
                .id(UUID.randomUUID().toString())
                .type("MEMORY_EVENT")
                .timestamp(Instant.now().toString())
                .source("memory-service")
                .userId(userId)
                .payload(Map.of("action", action, "memory", memory)) // Serialize Memory object
                .build();
        publishEvent(appEvent);
    }

    // Placeholder for Orchestration Event
    public void publishOrchestrationEvent(String userId, Object orchestrationPayload, String eventType) {
        AppEventDTO appEvent = AppEventDTO.builder()
                .id(UUID.randomUUID().toString())
                .type("ORCHESTRATION_EVENT")
                .timestamp(Instant.now().toString())
                .source("orchestration-service")
                .userId(userId)
                .payload(Map.of("type", eventType, "payload", orchestrationPayload))
                .build();
        publishEvent(appEvent);
    }

    // Placeholder for World Model Event
    public void publishWorldModelEvent(String userId, Object worldModelPayload, String eventType) {
        AppEventDTO appEvent = AppEventDTO.builder()
                .id(UUID.randomUUID().toString())
                .type("WORLD_MODEL_EVENT")
                .timestamp(Instant.now().toString())
                .source("world-model-service")
                .userId(userId)
                .payload(Map.of("type", eventType, "payload", worldModelPayload))
                .build();
        publishEvent(appEvent);
    }

    // Placeholder for Observability Event
    public void publishObservabilityEvent(String userId, Object observabilityPayload, String eventType) {
        AppEventDTO appEvent = AppEventDTO.builder()
                .id(UUID.randomUUID().toString())
                .type("OBSERVABILITY_TELEMETRY")
                .timestamp(Instant.now().toString())
                .source("observability-service")
                .userId(userId)
                .payload(Map.of("type", eventType, "payload", observabilityPayload))
                .build();
        publishEvent(appEvent);
    }

    // Placeholder for Safety Event
    public void publishSafetyEvent(String userId, Object safetyPayload, String eventType) {
        AppEventDTO appEvent = AppEventDTO.builder()
                .id(UUID.randomUUID().toString())
                .type("SAFETY_ALERT")
                .timestamp(Instant.now().toString())
                .source("safety-service")
                .userId(userId)
                .payload(Map.of("type", eventType, "payload", safetyPayload))
                .build();
        publishEvent(appEvent);
    }

    // Placeholder for Robotics Event
    public void publishRoboticsEvent(String userId, Object roboticsPayload, String eventType) {
        AppEventDTO appEvent = AppEventDTO.builder()
                .id(UUID.randomUUID().toString())
                .type("ROBOTICS_TELEMETRY")
                .timestamp(Instant.now().toString())
                .source("robotics-service")
                .userId(userId)
                .payload(Map.of("type", eventType, "payload", roboticsPayload))
                .build();
        publishEvent(appEvent);
    }

    // Placeholder for Planning Event
    public void publishPlanningEvent(String userId, Object planningPayload, String eventType) {
        AppEventDTO appEvent = AppEventDTO.builder()
                .id(UUID.randomUUID().toString())
                .type("PLANNING_EVENT")
                .timestamp(Instant.now().toString())
                .source("planning-service")
                .userId(userId)
                .payload(Map.of("type", eventType, "payload", planningPayload))
                .build();
        publishEvent(appEvent);
    }
}
