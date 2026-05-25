package Future.Jarvis.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Environmental Event Entity - Tracks real-world perception events
 * Captures user activity, screen changes, voice input, visual changes, etc.
 */
@Entity
@Table(name = "environmental_events", indexes = {
        @Index(name = "idx_user_id_ee", columnList = "user_id"),
        @Index(name = "idx_event_type_ee", columnList = "event_type"),
        @Index(name = "idx_timestamp_ee", columnList = "event_timestamp")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EnvironmentalEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String userId;

    @Column(nullable = false)
    private String eventType; // VOICE_INPUT, SCREEN_CHANGE, IMAGE_UPLOAD, APP_SWITCH, VOICE_ACTIVITY, MICROPHONE_ACTIVE, CAMERA_ACTIVE, DOCUMENT_DETECTED

    @Column(columnDefinition = "LONGTEXT")
    private String eventData; // JSON: detailed event information

    private String sourceDevice; // Device where event originated

    private String sourceApplication; // Application involved

    private Integer durationMillis; // Event duration if applicable

    private Double intensity; // 0.0-1.0 importance/intensity rating

    private String triggeringGoal; // Associated goal if any

    @Builder.Default
    private Boolean requiresImmediateAttention = false;

    @Builder.Default
    private Boolean processingStarted = false;

    @Builder.Default
    private Boolean processingCompleted = false;

    @Column(columnDefinition = "LONGTEXT")
    private String processingResult; // AI processing result

    private Long associatedPerceptualMemoryId; // Link to stored perception

    private Long associatedContextId; // Link to multimodal context

    @Column(nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime eventTimestamp = LocalDateTime.now();

    private LocalDateTime processedAt;

    @Column(nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    /**
     * Mark event as requiring immediate processing
     */
    public void flagForImmediateProcessing() {
        this.requiresImmediateAttention = true;
    }

    /**
     * Mark event as begun processing
     */
    public void startProcessing() {
        this.processingStarted = true;
    }

    /**
     * Mark event as completely processed
     */
    public void completeProcessing(String result) {
        this.processingCompleted = true;
        this.processingResult = result;
        this.processedAt = LocalDateTime.now();
    }

    /**
     * Check if event is pending processing
     */
    public Boolean isPending() {
        return !processingCompleted;
    }

    /**
     * Get age of event in milliseconds
     */
    public Long getAgeMillis() {
        return java.time.temporal.ChronoUnit.MILLIS.between(eventTimestamp, LocalDateTime.now());
    }
}

