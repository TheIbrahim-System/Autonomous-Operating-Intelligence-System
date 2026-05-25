package Future.Jarvis.cognition;

import Future.Jarvis.entities.CognitiveEvent;
import Future.Jarvis.repositories.CognitiveEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Event Bus for Stage 4: Event-Driven Cognition System
 * Manages cognitive events and publishes them to registered subscribers.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CognitiveEventBus {

    private final CognitiveEventRepository eventRepository;
    private final CognitiveObservabilityService observabilityService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    // Event subscribers: eventType -> list of consumers
    private final Map<CognitiveEvent.EventType, List<Consumer<CognitiveEvent>>> subscribers = new ConcurrentHashMap<>();

    /**
     * Publish a cognitive event to the bus
     */
    public CognitiveEvent publishEvent(Long userId, CognitiveEvent.EventType eventType,
                                       String eventName, String sourceEntity, Long sourceEntityId,
                                       Object eventData, int priority) {
        log.info("Publishing cognitive event: {} for user {}: {}", eventType, userId, eventName);

        CognitiveEvent event = CognitiveEvent.builder()
                .userId(userId)
                .eventType(eventType)
                .eventName(eventName)
                .sourceEntity(sourceEntity)
                .sourceEntityId(sourceEntityId)
                .eventData(serializeData(eventData))
                .createdAt(LocalDateTime.now())
                .priority(priority)
                .processed(false)
                .impactLevel(CognitiveEvent.ImpactLevel.MEDIUM)
                .build();

        CognitiveEvent saved = eventRepository.save(event);
        observabilityService.logEventPublished(userId, saved);

        // Notify subscribers
        notifySubscribers(saved);

        return saved;
    }

    /**
     * Subscribe to events of a specific type
     */
    public void subscribe(CognitiveEvent.EventType eventType, Consumer<CognitiveEvent> handler) {
        subscribers.computeIfAbsent(eventType, k -> new CopyOnWriteArrayList<>()).add(handler);
        log.debug("Subscriber registered for event type: {}", eventType);
    }

    /**
     * Notify all subscribers of an event
     */
    private void notifySubscribers(CognitiveEvent event) {
        var handlers = subscribers.get(event.getEventType());
        if (handlers != null) {
            for (Consumer<CognitiveEvent> handler : handlers) {
                try {
                    handler.accept(event);
                } catch (Exception e) {
                    log.error("Error in event handler for {}: {}", event.getEventType(), e.getMessage());
                }
            }
        }
    }

    /**
     * Mark event as processed
     */
    public void markEventProcessed(Long eventId, String cognitiveDecisions) {
        CognitiveEvent event = eventRepository.findById(eventId)
                .orElseThrow(() -> new IllegalArgumentException("Event not found"));

        event.setProcessed(true);
        event.setProcessedAt(LocalDateTime.now());
        event.setCognitiveDecisions(cognitiveDecisions);

        eventRepository.save(event);
        log.debug("Event {} marked as processed", eventId);
    }

    /**
     * Get unprocessed events for a user, ordered by priority
     */
    public List<CognitiveEvent> getUnprocessedEvents(Long userId) {
        return eventRepository.findByUserIdAndProcessedFalseOrderByPriorityDescCreatedAtDesc(userId);
    }

    /**
     * Get recent events for a user
     */
    public List<CognitiveEvent> getRecentEvents(Long userId, int limit) {
        List<CognitiveEvent> events = eventRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return events.stream().limit(limit).toList();
    }

    /**
     * Get events of specific type
     */
    public List<CognitiveEvent> getEventsByType(Long userId, CognitiveEvent.EventType eventType) {
        return eventRepository.findByUserIdAndEventTypeOrderByCreatedAtDesc(userId, eventType);
    }

    /**
     * Count unprocessed events
     */
    public Long countUnprocessedEvents(Long userId) {
        return eventRepository.countByUserIdAndProcessedFalse(userId);
    }

    /**
     * Clear old events (older than specified days)
     */
    public void clearOldEvents(Long userId, int daysOld) {
        LocalDateTime cutoffDate = LocalDateTime.now().minusDays(daysOld);
        List<CognitiveEvent> oldEvents = eventRepository.findByUserIdAndProcessedTrue(userId)
                .stream()
                .filter(e -> e.getProcessedAt() != null && e.getProcessedAt().isBefore(cutoffDate))
                .toList();

        eventRepository.deleteAll(oldEvents);
        log.info("Cleaned up {} old events for user {}", oldEvents.size(), userId);
    }

    /**
     * Get event statistics
     */
    public Map<String, Object> getEventStatistics(Long userId) {
        List<CognitiveEvent> allEvents = eventRepository.findByUserIdOrderByCreatedAtDesc(userId);

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalEvents", allEvents.size());
        stats.put("unprocessedCount", countUnprocessedEvents(userId));

        // Count by type
        Map<CognitiveEvent.EventType, Long> countByType = new HashMap<>();
        for (CognitiveEvent.EventType type : CognitiveEvent.EventType.values()) {
            long count = allEvents.stream()
                    .filter(e -> e.getEventType() == type)
                    .count();
            if (count > 0) {
                countByType.put(type, count);
            }
        }
        stats.put("countByType", countByType);

        // Average processing time
        var avgProcessingTime = allEvents.stream()
                .filter(e -> e.getProcessed() && e.getProcessedAt() != null)
                .mapToDouble(e -> Duration.between(e.getCreatedAt(), e.getProcessedAt()).toMillis() / 1000.0)
                .average();

        if (avgProcessingTime.isPresent()) {
            stats.put("averageProcessingTimeSeconds", avgProcessingTime.getAsDouble());
        }

        return stats;
    }

    /**
     * Serialize event data to JSON
     */
    private String serializeData(Object data) {
        try {
            return objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            log.error("Error serializing event data: {}", e.getMessage());
            return "{}";
        }
    }

    /**
     * Deserialize event data from JSON
     */
    public <T> T deserializeData(String data, Class<T> type) {
        try {
            return objectMapper.readValue(data, type);
        } catch (Exception e) {
            log.error("Error deserializing event data: {}", e.getMessage());
            return null;
        }
    }
}


