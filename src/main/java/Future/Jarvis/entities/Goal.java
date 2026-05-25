package Future.Jarvis.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Goal entity for Stage 4: Autonomous Cognition + Planning System
 * Represents long-term and short-term goals with tracking and execution history.
 */
@Entity
@Table(name = "goals")
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Getter
@Setter
public class Goal {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String objective;

    @Column(length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GoalStatus status; // ACTIVE, PAUSED, COMPLETED, FAILED

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GoalPriority priority; // CRITICAL, HIGH, MEDIUM, LOW

    /**
     * Progress percentage (0-100)
     */
    @Column(nullable = false)
    @Builder.Default
    private Integer progressPercentage = 0;

    /**
     * Comma-separated list of parent goal IDs (dependencies)
     */
    @Column(length = 1000)
    private String dependencyGoalIds;

    @Column(nullable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime targetDate;

    private LocalDateTime completedAt;

    /**
     * How many times this goal has been executed
     */
    @Builder.Default
    private Integer executionCount = 0;

    /**
     * Last execution timestamp
     */
    private LocalDateTime lastExecutedAt;

    /**
     * JSON array of execution history records
     */
    @Column(columnDefinition = "TEXT")
    private String executionHistory;

    /**
     * Reflection notes on progress
     */
    @Column(columnDefinition = "TEXT")
    private String reflectionNotes;

    /**
     * Current obstacles or blockers
     */
    @Column(columnDefinition = "TEXT")
    private String currentObstacles;

    /**
     * Associated subtasks
     */
    @Column(columnDefinition = "TEXT")
    private String subtaskIds; // Comma-separated

    /**
     * Cognitive confidence score (0-1.0)
     */
    @Builder.Default
    private Double confidenceScore = 0.5;

    public enum GoalStatus {
        ACTIVE, PAUSED, COMPLETED, FAILED
    }

    public enum GoalPriority {
        CRITICAL, HIGH, MEDIUM, LOW
    }
}

