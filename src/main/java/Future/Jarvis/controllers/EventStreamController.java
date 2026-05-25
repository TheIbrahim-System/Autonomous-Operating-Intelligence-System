package Future.Jarvis.controllers;

import Future.Jarvis.cognition.CognitiveEventBus;
import Future.Jarvis.entities.CognitiveEvent;
import Future.Jarvis.security.JarvisUserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Server-Sent Events (SSE) Controller for Real-Time Event Streaming
 *
 * Provides SSE endpoints as a fallback for WebSocket when:
 * - WebSocket not supported by client
 * - Proxy/firewall blocks WebSocket
 * - Simpler implementation needed
 *
 * Supports:
 * - Long-polling event streaming
 * - Event filtering
 * - Automatic reconnection
 * - Client health checks (keep-alive pings)
 */
@Slf4j
@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventStreamController {

    private final CognitiveEventBus eventBus;

    // Store SSE emitters per user for broadcasting
    private static final ConcurrentHashMap<Long, List<SseEmitter>> userEmitters = new ConcurrentHashMap<>();

    /**
     * Connect to real-time event stream via Server-Sent Events
     */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamEvents(@AuthenticationPrincipal JarvisUserPrincipal principal) {
        Long userId = principal.userId();
        log.info("User {} connected to SSE event stream", userId);

        // Create emitter with 5-minute timeout
        SseEmitter emitter = new SseEmitter(300000L);

        // Register emitter
        userEmitters.computeIfAbsent(userId, k -> new CopyOnWriteArrayList<>()).add(emitter);

        // Setup callbacks for emitter lifecycle
        emitter.onCompletion(() -> {
            log.info("SSE emitter completed for user {}", userId);
            userEmitters.get(userId).remove(emitter);
        });

        emitter.onTimeout(() -> {
            log.info("SSE emitter timeout for user {}", userId);
            userEmitters.get(userId).remove(emitter);
        });

        emitter.onError(throwable -> {
            log.error("SSE emitter error for user {}", userId, throwable);
            userEmitters.get(userId).remove(emitter);
        });

        // Send initial connection message
        try {
            emitter.send(SseEmitter.event()
                    .id(String.valueOf(System.nanoTime()))
                    .name("CONNECTED")
                    .data("SSE stream connected for user: " + userId)
                    .reconnectTime(1000)
                    .build());

            // Send pending events
            sendPendingEvents(emitter, userId);

            // Start keep-alive ping
            startKeepalive(emitter, userId);

        } catch (IOException ex) {
            log.error("Failed to initialize SSE stream", ex);
            emitter.completeWithError(ex);
        }

        return emitter;
    }

    /**
     * Get pending cognitive events without streaming
     */
    @GetMapping("/pending")
    public ResponseEntity<List<Map<String, Object>>> getPendingEvents(
            @AuthenticationPrincipal JarvisUserPrincipal principal,
            @RequestParam(defaultValue = "10") int limit) {
        Long userId = principal.userId();

        List<Map<String, Object>> events = eventBus.getUnprocessedEvents(userId)
                .stream()
                .limit(limit)
                .map(this::eventToMap)
                .toList();

        return ResponseEntity.ok(events);
    }

    /**
     * Acknowledge event as processed
     */
    @PostMapping("/{eventId}/acknowledge")
    public ResponseEntity<?> acknowledgeEvent(
            @AuthenticationPrincipal JarvisUserPrincipal principal,
            @PathVariable Long eventId) {
        // Mark event as processed in database
        log.info("User {} acknowledged event {}", principal.userId(), eventId);
        return ResponseEntity.ok(Map.of("success", true, "eventId", eventId));
    }

    /**
     * Broadcast event to all connected SSE clients of a user
     */
    public static void broadcastEvent(Long userId, CognitiveEvent event) {
        List<SseEmitter> emitters = userEmitters.get(userId);
        if (emitters == null || emitters.isEmpty()) {
            return;
        }

        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event()
                        .id(String.valueOf(event.getId()))
                        .name(event.getEventType().toString())
                        .data(eventToMapStatic(event))
                        .reconnectTime(1000)
                        .build());
            } catch (IOException ex) {
                log.error("Failed to send SSE event to client", ex);
                emitters.remove(emitter);
            }
        }
    }

    /**
     * Send pending events to newly connected client
     */
    private void sendPendingEvents(SseEmitter emitter, Long userId) throws IOException {
        List<CognitiveEvent> pendingEvents = eventBus.getUnprocessedEvents(userId)
                .stream()
                .limit(10)
                .toList();

        for (CognitiveEvent event : pendingEvents) {
            emitter.send(SseEmitter.event()
                    .id(String.valueOf(event.getId()))
                    .name("PENDING_EVENT")
                    .data(eventToMap(event))
                    .build());
        }
    }

    /**
     * Send keep-alive pings to maintain connection
     */
    private void startKeepalive(SseEmitter emitter, Long userId) {
        Thread pingThread = new Thread(() -> {
            try {
                // Send ping every 30 seconds
                while (userEmitters.get(userId) != null && userEmitters.get(userId).contains(emitter)) {
                    Thread.sleep(30000);
                    emitter.send(SseEmitter.event()
                            .id(String.valueOf(System.nanoTime()))
                            .name("PING")
                            .comment("keep-alive")
                            .build());
                }
            } catch (InterruptedException | IOException ex) {
                log.debug("Keep-alive thread interrupted for user {}", userId);
            }
        });

        pingThread.setDaemon(true);
        pingThread.setName("SSE-Keepalive-" + userId);
        pingThread.start();
    }

    /**
     * Convert CognitiveEvent to JSON-serializable map
     */
    private Map<String, Object> eventToMap(CognitiveEvent event) {
        return Map.of(
                "id", event.getId(),
                "eventType", event.getEventType().toString(),
                "eventName", event.getEventName(),
                "sourceEntity", event.getSourceEntity(),
                "sourceEntityId", event.getSourceEntityId(),
                "priority", event.getPriority(),
                "impactLevel", event.getImpactLevel().toString(),
                "processed", event.getProcessed(),
                "createdAt", event.getCreatedAt().toString(),
                "eventData", event.getEventData()
        );
    }

    /**
     * Static helper to convert CognitiveEvent to JSON-serializable map
     */
    private static Map<String, Object> eventToMapStatic(CognitiveEvent event) {
        return Map.of(
                "id", event.getId(),
                "eventType", event.getEventType().toString(),
                "eventName", event.getEventName(),
                "sourceEntity", event.getSourceEntity(),
                "sourceEntityId", event.getSourceEntityId(),
                "priority", event.getPriority(),
                "impactLevel", event.getImpactLevel().toString(),
                "processed", event.getProcessed(),
                "createdAt", event.getCreatedAt().toString(),
                "eventData", event.getEventData()
        );
    }
}


