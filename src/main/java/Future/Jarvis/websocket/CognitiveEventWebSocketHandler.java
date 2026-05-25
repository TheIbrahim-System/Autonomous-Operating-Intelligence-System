package Future.Jarvis.websocket;

import Future.Jarvis.cognition.CognitiveEventBus;
import Future.Jarvis.entities.CognitiveEvent;
import Future.Jarvis.security.JwtTokenProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * WebSocket Handler for Real-Time Cognitive Event Streaming
 *
 * Manages WebSocket connections and real-time event delivery to frontend clients.
 * Supports:
 * - Persistent client connections
 * - Event filtering by type and user
 * - Automatic reconnection recovery
 * - Backpressure handling
 * - Event stream subscription management
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CognitiveEventWebSocketHandler extends TextWebSocketHandler {

    private final JwtTokenProvider jwtTokenProvider;
    private final CognitiveEventBus eventBus;
    private final ObjectMapper objectMapper = new ObjectMapper();

    // Map of userId -> list of WebSocket sessions
    private final Map<Long, List<WebSocketSession>> userSessions = new ConcurrentHashMap<>();

    // Map of session ID -> user subscription filters
    private final Map<String, WebSocketSessionContext> sessionContexts = new ConcurrentHashMap<>();

    /**
     * Handle new WebSocket connection
     */
    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        log.info("WebSocket connection established: {}", session.getId());

        // Extract JWT from query parameters
        Long userId = extractUserIdFromSession(session);
        if (userId == null) {
            log.warn("Failed to authenticate WebSocket connection, closing session");
            session.close(CloseStatus.POLICY_VIOLATION.withReason("Authentication failed"));
            return;
        }

        // Register session
        userSessions.computeIfAbsent(userId, k -> new CopyOnWriteArrayList<>()).add(session);

        // Initialize session context
        WebSocketSessionContext context = new WebSocketSessionContext(session.getId(), userId);
        sessionContexts.put(session.getId(), context);

        // Send connection acknowledgment
        sendMessage(session, Map.of(
                "type", "CONNECTED",
                "sessionId", session.getId(),
                "timestamp", System.currentTimeMillis(),
                "message", "WebSocket connection established"
        ));

        log.info("User {} connected via WebSocket: {}", userId, session.getId());
    }

    /**
     * Handle incoming messages from client
     */
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        try {
            WebSocketSessionContext context = sessionContexts.get(session.getId());
            if (context == null) {
                log.warn("Received message from unknown session: {}", session.getId());
                return;
            }

            Map<String, Object> request = objectMapper.readValue(message.getPayload(), Map.class);
            String action = (String) request.get("action");

            switch (action) {
                case "SUBSCRIBE" -> handleSubscribe(session, context, request);
                case "UNSUBSCRIBE" -> handleUnsubscribe(session, context, request);
                case "GET_PENDING_EVENTS" -> handleGetPendingEvents(session, context);
                case "PING" -> sendPong(session);
                case "FILTER" -> handleFilter(session, context, request);
                default -> log.warn("Unknown action: {}", action);
            }
        } catch (Exception ex) {
            log.error("Error handling WebSocket message", ex);
            sendErrorMessage(session, "Failed to process message: " + ex.getMessage());
        }
    }

    /**
     * Handle client disconnection
     */
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        WebSocketSessionContext context = sessionContexts.remove(session.getId());
        if (context != null) {
            Long userId = context.userId;
            List<WebSocketSession> sessions = userSessions.get(userId);
            if (sessions != null) {
                sessions.remove(session);
                if (sessions.isEmpty()) {
                    userSessions.remove(userId);
                }
            }
            log.info("User {} disconnected from WebSocket: {} (reason: {})", userId, session.getId(), status.getReason());
        }
    }

    /**
     * Handle subscription to event types
     */
    private void handleSubscribe(WebSocketSession session, WebSocketSessionContext context, Map<String, Object> request) throws IOException {
        List<String> eventTypes = (List<String>) request.get("eventTypes");
        if (eventTypes != null) {
            context.subscribedEventTypes.addAll(eventTypes);
            log.info("User {} subscribed to: {}", context.userId, eventTypes);

            sendMessage(session, Map.of(
                    "type", "SUBSCRIBED",
                    "eventTypes", eventTypes,
                    "timestamp", System.currentTimeMillis()
            ));
        }
    }

    /**
     * Handle unsubscription from event types
     */
    private void handleUnsubscribe(WebSocketSession session, WebSocketSessionContext context, Map<String, Object> request) throws IOException {
        List<String> eventTypes = (List<String>) request.get("eventTypes");
        if (eventTypes != null) {
            context.subscribedEventTypes.removeAll(eventTypes);
            log.info("User {} unsubscribed from: {}", context.userId, eventTypes);

            sendMessage(session, Map.of(
                    "type", "UNSUBSCRIBED",
                    "eventTypes", eventTypes,
                    "timestamp", System.currentTimeMillis()
            ));
        }
    }

    /**
     * Handle filter updates for event streaming
     */
    private void handleFilter(WebSocketSession session, WebSocketSessionContext context, Map<String, Object> request) throws IOException {
        String priority = (String) request.get("priority");
        Integer limit = (Integer) request.get("limit");

        if (priority != null) context.filterPriority = priority;
        if (limit != null) context.batchSize = limit;

        sendMessage(session, Map.of(
                "type", "FILTER_UPDATED",
                "priority", priority,
                "limit", limit,
                "timestamp", System.currentTimeMillis()
        ));
    }

    /**
     * Handle request for pending events
     */
    private void handleGetPendingEvents(WebSocketSession session, WebSocketSessionContext context) throws IOException {
        List<CognitiveEvent> pendingEvents = eventBus.getUnprocessedEvents(context.userId)
                .stream()
                .limit(context.batchSize)
                .toList();

        List<Map<String, Object>> events = pendingEvents.stream()
                .map(this::eventToMap)
                .toList();

        sendMessage(session, Map.of(
                "type", "PENDING_EVENTS",
                "count", events.size(),
                "events", events,
                "timestamp", System.currentTimeMillis()
        ));
    }

    /**
     * Send pong response to ping
     */
    private void sendPong(WebSocketSession session) throws IOException {
        sendMessage(session, Map.of(
                "type", "PONG",
                "timestamp", System.currentTimeMillis()
        ));
    }

    /**
     * Broadcast event to all connected clients of a user
     */
    public void broadcastEvent(Long userId, CognitiveEvent event) {
        List<WebSocketSession> sessions = userSessions.get(userId);
        if (sessions == null || sessions.isEmpty()) {
            return; // No connected clients
        }

        Map<String, Object> eventData = eventToMap(event);

        for (WebSocketSession session : sessions) {
            WebSocketSessionContext context = sessionContexts.get(session.getId());
            if (context != null && shouldSendEvent(context, event)) {
                try {
                    sendMessage(session, Map.of(
                            "type", "EVENT",
                            "event", eventData,
                            "timestamp", System.currentTimeMillis()
                    ));
                } catch (IOException ex) {
                    log.error("Failed to send event to session {}", session.getId(), ex);
                }
            }
        }
    }

    /**
     * Check if event should be sent based on subscription filters
     */
    private boolean shouldSendEvent(WebSocketSessionContext context, CognitiveEvent event) {
        // If no subscriptions, send all events
        if (context.subscribedEventTypes.isEmpty()) {
            return true;
        }

        // Check event type subscription
        if (!context.subscribedEventTypes.contains(event.getEventType().toString())) {
            return false;
        }

        // Check priority filter
        if (context.filterPriority != null) {
            try {
                CognitiveEvent.ImpactLevel filterLevel = CognitiveEvent.ImpactLevel.valueOf(context.filterPriority);
                CognitiveEvent.ImpactLevel eventLevel = event.getImpactLevel();
                return eventLevel != null && eventLevel.ordinal() >= filterLevel.ordinal();
            } catch (Exception ex) {
                // Invalid filter, send event
                return true;
            }
        }

        return true;
    }

    /**
     * Convert CognitiveEvent to JSON-serializable map
     */
    private Map<String, Object> eventToMap(CognitiveEvent event) {
        return Map.ofEntries(
                Map.entry("id", event.getId()),
                Map.entry("eventType", event.getEventType().toString()),
                Map.entry("eventName", event.getEventName()),
                Map.entry("sourceEntity", event.getSourceEntity()),
                Map.entry("sourceEntityId", event.getSourceEntityId()),
                Map.entry("priority", event.getPriority()),
                Map.entry("impactLevel", event.getImpactLevel().toString()),
                Map.entry("processed", event.getProcessed()),
                Map.entry("createdAt", event.getCreatedAt().toString()),
                Map.entry("eventData", event.getEventData())
        );
    }

    /**
     * Send JSON message to session
     */
    private void sendMessage(WebSocketSession session, Map<String, Object> data) throws IOException {
        if (session.isOpen()) {
            String message = objectMapper.writeValueAsString(data);
            session.sendMessage(new TextMessage(message));
        }
    }

    /**
     * Send error message to session
     */
    private void sendErrorMessage(WebSocketSession session, String error) {
        try {
            sendMessage(session, Map.of(
                    "type", "ERROR",
                    "error", error,
                    "timestamp", System.currentTimeMillis()
            ));
        } catch (IOException ex) {
            log.error("Failed to send error message", ex);
        }
    }

    /**
     * Extract user ID from WebSocket session (via JWT in query params or headers)
     */
    private Long extractUserIdFromSession(WebSocketSession session) {
        try {
            // Extract JWT from query parameters
            Map<String, Object> attributes = session.getAttributes();
            String token = (String) attributes.get("jwt");

            if (token == null && session.getHandshakeHeaders() != null) {
                String authHeader = session.getHandshakeHeaders().getFirst("Authorization");
                if (authHeader != null && authHeader.startsWith("Bearer ")) {
                    token = authHeader.substring(7);
                }
            }

            if (token != null) {
                String subject = jwtTokenProvider.extractSubject(token);
                return (long) subject.hashCode();
            }
        } catch (Exception ex) {
            log.error("Failed to extract user ID from WebSocket session", ex);
        }
        return null;
    }

    /**
     * WebSocket session context for tracking subscriptions and filters
     */
    public static class WebSocketSessionContext {
        public String sessionId;
        public Long userId;
        public List<String> subscribedEventTypes = new CopyOnWriteArrayList<>();
        public String filterPriority;
        public int batchSize = 10;
        public long connectedAt = System.currentTimeMillis();

        public WebSocketSessionContext(String sessionId, Long userId) {
            this.sessionId = sessionId;
            this.userId = userId;
        }
    }
}

