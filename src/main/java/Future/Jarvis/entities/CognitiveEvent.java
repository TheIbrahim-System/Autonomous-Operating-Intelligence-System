package Future.Jarvis.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * CognitiveEvent entity for Stage 4: Event-Driven Cognition System
 * Tracks system events that trigger cognitive processes.
 */
@Entity
@Table(name = "cognitive_events", indexes = {
    @Index(name = "idx_cognitive_event_userId", columnList = "userId"),
    @Index(name = "idx_cognitive_event_userId_processed", columnList = "userId, processed")
})
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Getter
@Setter
public class CognitiveEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private EventType eventType;

    @Column(nullable = false)
    private String eventName;

    /**
     * The entity that triggered the event (user_message, memory_update, task_completion, etc.)
     */
    @Column(nullable = false)
    private String sourceEntity;

    /**
     * Reference ID of the source entity
     */
    private Long sourceEntityId;

    /**
     * JSON content of the event
     */
    @Column(columnDefinition = "TEXT")
    private String eventData;

    @Column(nullable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    /**
     * Priority of cognitive processing (1-5)
     */
    @Column(nullable = false)
    @Builder.Default
    private Integer priority = 3;

    /**
     * Has this event been processed by the cognitive loop?
     */
    @Builder.Default
    private Boolean processed = false;

    private LocalDateTime processedAt;

    /**
     * Cognitive decisions triggered by this event (JSON)
     */
    @Column(columnDefinition = "TEXT")
    private String cognitiveDecisions;

    /**
     * Impact level on system state
     */
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private ImpactLevel impactLevel = ImpactLevel.MEDIUM;

    public enum EventType {
        USER_MESSAGE, MEMORY_UPDATE, TASK_COMPLETION, TASK_FAILURE,
        GOAL_CREATED, GOAL_UPDATED, GOAL_COMPLETED, GOAL_FAILED,
        EXECUTION_SCHEDULED, EXECUTION_FAILED, REFLECTION_TRIGGERED,
        PATTERN_DETECTED, ANOMALY_DETECTED, TIMEOUT, SYSTEM_EVENT
    }

    public enum ImpactLevel {
        LOW, MEDIUM, HIGH, CRITICAL
    }
}

