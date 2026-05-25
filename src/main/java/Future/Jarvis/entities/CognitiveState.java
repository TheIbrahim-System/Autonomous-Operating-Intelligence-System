package Future.Jarvis.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * CognitiveState entity for Stage 4: Internal System State Model
 * Tracks the cognitive awareness layer of the system.
 */
@Entity
@Table(name = "cognitive_state")
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Getter
@Setter
public class CognitiveState {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Long userId;

    /**
     * Current cognitive load (0.0 - 1.0)
     * Indicates system capacity
     */
    @Column(nullable = false)
    @Builder.Default
    private Double cognitiveLoad = 0.0;

    /**
     * Number of active goals
     */
    @Builder.Default
    private Integer activeGoalsCount = 0;

    /**
     * Number of pending plans
     */
    @Builder.Default
    private Integer pendingPlansCount = 0;

    /**
     * Number of unprocessed events
     */
    @Builder.Default
    private Integer unprocessedEventsCount = 0;

    /**
     * Memory confidence score (0.0 - 1.0)
     * How confident is system in its memory accuracy?
     */
    @Column(nullable = false)
    @Builder.Default
    private Double memoryConfidenceScore = 0.5;

    /**
     * Reasoning confidence (0.0 - 1.0)
     * How confident in current decisions?
     */
    @Column(nullable = false)
    @Builder.Default
    private Double reasoningConfidenceScore = 0.5;

    /**
     * Current focus goal ID (what system is prioritizing)
     */
    private Long focusGoalId;

    /**
     * Last successful cognitive cycle completion
     */
    private LocalDateTime lastCognitiveCycleAt;

    /**
     * Last failed cognitive operation
     */
    private LocalDateTime lastFailureAt;

    /**
     * Failure count since last success
     */
    @Builder.Default
    private Integer failureCount = 0;

    /**
     * System energy level (0-100) - affects autonomous execution frequency
     */
    @Builder.Default
    private Integer energyLevel = 50;

    /**
     * Is system in reflection mode?
     */
    @Builder.Default
    private Boolean reflectionModeActive = false;

    /**
     * Last reflection timestamp
     */
    private LocalDateTime lastReflectionAt;

    /**
     * System state metadata (JSON)
     */
    @Column(columnDefinition = "TEXT")
    private String stateMetadata;

    /**
     * When this state was last updated
     */
    @Column(nullable = false)
    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();

    /**
     * Performance metrics in JSON format
     */
    @Column(columnDefinition = "TEXT")
    private String performanceMetrics;
}

