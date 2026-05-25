package Future.Jarvis.perception.services;

import Future.Jarvis.entities.EnvironmentalEvent;
import Future.Jarvis.repositories.EnvironmentalEventRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Environmental Event System
 *
 * Tracks real-world perception events and integrates them into cognitive processing.
 * Events from: voice, visual, screen, applications, sensors, user activity
 */
@Slf4j
@Service
public class EnvironmentalEventService {

    @Autowired
    private EnvironmentalEventRepository environmentalEventRepository;

    /**
     * Emit an environmental event
     */
    public EnvironmentalEvent emitEvent(String userId, String eventType, String eventData,
                                       String sourceDevice, Double intensity) {
        log.info("Emitting event for user: {}, type: {}, intensity: {}", userId, eventType, intensity);

        EnvironmentalEvent event = EnvironmentalEvent.builder()
            .userId(userId)
            .eventType(eventType)
            .eventData(eventData)
            .sourceDevice(sourceDevice)
            .intensity(intensity)
            .processingStarted(false)
            .processingCompleted(false)
            .eventTimestamp(LocalDateTime.now())
            .createdAt(LocalDateTime.now())
            .build();

        EnvironmentalEvent saved = environmentalEventRepository.save(event);
        log.debug("Event emitted: {} (id: {})", eventType, saved.getId());

        // High intensity events are prioritized
        if (intensity >= 0.8) {
            event.flagForImmediateProcessing();
        }

        return saved;
    }

    /**
     * Get pending events for processing
     */
    public List<EnvironmentalEvent> getPendingEvents(String userId) {
        return environmentalEventRepository.findPendingEvents(userId);
    }

    /**
     * Get high-priority events requiring immediate attention
     */
    public List<EnvironmentalEvent> getHighPriorityEvents(String userId) {
        return environmentalEventRepository.findHighPriorityEvents(userId);
    }

    /**
     * Mark event as processing started
     */
    public void startProcessingEvent(Long eventId) {
        EnvironmentalEvent event = environmentalEventRepository.findById(eventId).orElse(null);
        if (event != null) {
            event.startProcessing();
            environmentalEventRepository.save(event);
            log.debug("Event processing started: {}", eventId);
        }
    }

    /**
     * Mark event as complete with result
     */
    public void completeEventProcessing(Long eventId, String result) {
        EnvironmentalEvent event = environmentalEventRepository.findById(eventId).orElse(null);
        if (event != null) {
            event.completeProcessing(result);
            environmentalEventRepository.save(event);
            log.debug("Event processing completed: {}", eventId);
        }
    }

    /**
     * Get recent events
     */
    public List<EnvironmentalEvent> getRecentEvents(String userId, int minutesBack) {
        LocalDateTime since = LocalDateTime.now().minusMinutes(minutesBack);
        return environmentalEventRepository.findRecentEvents(userId, since);
    }

    /**
     * Get events by type
     */
    public List<EnvironmentalEvent> getEventsByType(String userId, String eventType) {
        return environmentalEventRepository.findByUserIdAndEventType(userId, eventType);
    }

    /**
     * Get event processing statistics
     */
    public Map<String, Object> getEventStatistics(String userId) {
        List<EnvironmentalEvent> allEvents = environmentalEventRepository.findByUserId(userId);

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalEvents", allEvents.size());
        stats.put("pendingEvents", environmentalEventRepository.countPendingEvents(userId));
        stats.put("highPriorityEvents", getHighPriorityEvents(userId).size());

        // Group by type
        Map<String, Long> byType = new HashMap<>();
        for (EnvironmentalEvent event : allEvents) {
            byType.put(event.getEventType(), byType.getOrDefault(event.getEventType(), 0L) + 1);
        }
        stats.put("byEventType", byType);

        // Processing stats
        long processed = allEvents.stream().filter(EnvironmentalEvent::getProcessingCompleted).count();
        stats.put("processedEvents", processed);
        stats.put("processingRate", allEvents.isEmpty() ? 0 : (processed * 100.0 / allEvents.size()));

        // Average intensity
        double avgIntensity = allEvents.stream()
            .mapToDouble(e -> e.getIntensity() != null ? e.getIntensity() : 0.5)
            .average()
            .orElse(0.5);
        stats.put("averageIntensity", avgIntensity);

        return stats;
    }

    /**
     * Handle voice activity detection event
     */
    public EnvironmentalEvent emitVoiceActivityEvent(String userId, Double voiceLevel, Boolean isActive) {
        String eventData = String.format("{\"voiceLevel\": %.2f, \"isActive\": %b}", voiceLevel, isActive);
        return emitEvent(userId, "VOICE_ACTIVITY", eventData, "microphone", voiceLevel);
    }

    /**
     * Handle screen change event
     */
    public EnvironmentalEvent emitScreenChangeEvent(String userId, String newApplication, String screenContent) {
        String eventData = String.format("{\"application\": \"%s\", \"content_length\": %d}",
            newApplication, screenContent.length());
        return emitEvent(userId, "SCREEN_CHANGE", eventData, "display", 0.7);
    }

    /**
     * Handle application switch event
     */
    public EnvironmentalEvent emitApplicationSwitchEvent(String userId, String fromApp, String toApp) {
        String eventData = String.format("{\"from\": \"%s\", \"to\": \"%s\"}", fromApp, toApp);
        return emitEvent(userId, "APP_SWITCH", eventData, "window_manager", 0.6);
    }

    /**
     * Handle document detection event
     */
    public EnvironmentalEvent emitDocumentDetectedEvent(String userId, String documentType, Long memoryId) {
        String eventData = String.format("{\"documentType\": \"%s\", \"memoryId\": %d}", documentType, memoryId);
        EnvironmentalEvent event = emitEvent(userId, "DOCUMENT_DETECTED", eventData, "document_scanner", 0.8);
        event.setAssociatedPerceptualMemoryId(memoryId);
        return environmentalEventRepository.save(event);
    }

    /**
     * Handle image upload event
     */
    public EnvironmentalEvent emitImageUploadEvent(String userId, Long memoryId) {
        String eventData = String.format("{\"memoryId\": %d}", memoryId);
        EnvironmentalEvent event = emitEvent(userId, "IMAGE_UPLOAD", eventData, "upload", 0.75);
        event.setAssociatedPerceptualMemoryId(memoryId);
        return environmentalEventRepository.save(event);
    }

    /**
     * Get oldest unprocessed event
     */
    public Optional<EnvironmentalEvent> getOldestUnprocessedEvent(String userId) {
        return environmentalEventRepository.findOldestPendingEvent(userId);
    }

    /**
     * Process queue of events
     */
    public Integer processEventQueue(String userId, int maxEvents) {
        List<EnvironmentalEvent> unprocessed = getPendingEvents(userId)
            .stream()
            .limit(maxEvents)
            .toList();

        int processed = 0;
        for (EnvironmentalEvent event : unprocessed) {
            log.info("Processing event: {} (type: {})", event.getId(), event.getEventType());
            startProcessingEvent(event.getId());

            // Mark as complete (in production, would actually process)
            completeEventProcessing(event.getId(), "Processed: " + event.getEventType());
            processed++;
        }

        log.info("Processed {} events for user: {}", processed, userId);
        return processed;
    }

    /**
     * Get event timeline
     */
    public List<EnvironmentalEvent> getEventTimeline(String userId, int limitDays) {
        LocalDateTime since = LocalDateTime.now().minusDays(limitDays);
        return environmentalEventRepository.findRecentEvents(userId, since);
    }

    /**
     * Classify event urgency
     */
    public String classifyEventUrgency(EnvironmentalEvent event) {
        if (event.getRequiresImmediateAttention()) {
            return "CRITICAL";
        }
        if (event.getIntensity() != null) {
            if (event.getIntensity() >= 0.8) return "HIGH";
            if (event.getIntensity() >= 0.5) return "MEDIUM";
        }
        return "LOW";
    }

    /**
     * Cleanup old events
     */
    public void cleanupOldEvents(String userId, int daysToKeep) {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(daysToKeep);
        List<EnvironmentalEvent> allEvents = environmentalEventRepository.findByUserId(userId);

        List<EnvironmentalEvent> toDelete = allEvents.stream()
            .filter(e -> e.getEventTimestamp().isBefore(cutoff) && e.getProcessingCompleted())
            .toList();

        if (!toDelete.isEmpty()) {
            environmentalEventRepository.deleteAll(toDelete);
            log.info("Cleaned up {} old events for user: {}", toDelete.size(), userId);
        }
    }
}

