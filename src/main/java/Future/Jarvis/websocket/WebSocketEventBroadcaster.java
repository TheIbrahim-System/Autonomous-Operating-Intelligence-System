package Future.Jarvis.websocket;

import Future.Jarvis.cognition.CognitiveEventBus;
import Future.Jarvis.controllers.EventStreamController;
import Future.Jarvis.entities.CognitiveEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

/**
 * WebSocket Event Broadcaster Service
 *
 * Integrates with CognitiveEventBus to broadcast events to:
 * - WebSocket clients (via CognitiveEventWebSocketHandler)
 * - SSE clients (via EventStreamController)
 *
 * Ensures all connected clients receive real-time event updates.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WebSocketEventBroadcaster {

    private final CognitiveEventWebSocketHandler webSocketHandler;

    /**
     * Broadcast event to all connected clients of a user
     *
     * This method should be called whenever a CognitiveEvent is published
     * to ensure all frontend clients receive the update.
     */
    public void broadcastEvent(Long userId, CognitiveEvent event) {
        if (event == null || userId == null) {
            log.warn("Cannot broadcast null event or user ID");
            return;
        }

        log.debug("Broadcasting event {} to user {}: {}",
                event.getId(), userId, event.getEventType());

        try {
            // Broadcast to WebSocket clients
            webSocketHandler.broadcastEvent(userId, event);

            // Broadcast to SSE clients
            EventStreamController.broadcastEvent(userId, event);

        } catch (Exception ex) {
            log.error("Failed to broadcast event {} to user {}", event.getId(), userId, ex);
        }
    }

    /**
     * Broadcast event with additional context
     */
    public void broadcastEventWithContext(Long userId, CognitiveEvent event,
                                         String sourceSystem, String context) {
        if (event == null || userId == null) {
            log.warn("Cannot broadcast null event or user ID");
            return;
        }

        log.info("Broadcasting event from {}: {} ({})",
                sourceSystem, event.getEventType(), context);

        try {
            webSocketHandler.broadcastEvent(userId, event);
            EventStreamController.broadcastEvent(userId, event);
        } catch (Exception ex) {
            log.error("Failed to broadcast contextualized event", ex);
        }
    }

    /**
     * Broadcast multiple events to a user
     */
    public void broadcastEvents(Long userId, java.util.List<CognitiveEvent> events) {
        if (events == null || events.isEmpty()) {
            return;
        }

        for (CognitiveEvent event : events) {
            broadcastEvent(userId, event);
        }
    }

    /**
     * Broadcast event to all users (system-wide event)
     *
     * Used for system-level events that affect all users
     */
    public void broadcastSystemEvent(CognitiveEvent event) {
        log.info("Broadcasting system event: {}", event.getEventType());

        // For now, system events are handled per-user
        // Can be extended to support broadcast to all connected clients
        // This would require maintaining a global list of all connected sessions
    }
}

