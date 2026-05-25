package Future.Jarvis.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Perceptual Memory Entity - Stores multimodal perceptual observations
 * Integrates visual, audio, and environmental data into cognitive memory
 */
@Entity
@Table(name = "perceptual_memories", indexes = {
        @Index(name = "idx_user_id", columnList = "user_id"),
        @Index(name = "idx_modality", columnList = "modality"),
        @Index(name = "idx_timestamp", columnList = "created_at"),
        @Index(name = "idx_confidence", columnList = "confidence_score")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PerceptualMemory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String userId;

    @Column(nullable = false)
    private String modality; // TEXT, IMAGE, VOICE, SCREENSHOT, DOCUMENT, VIDEO, SENSOR

    @Column(columnDefinition = "LONGBLOB")
    private byte[] binaryContent; // Raw audio, image, or video data

    @Column(columnDefinition = "LONGTEXT")
    private String textualContent; // Transcribed, OCR'd, or semantic text

    @Column(columnDefinition = "LONGTEXT")
    private String extractedMetadata; // JSON: {objects, text, speakers, faces, etc}

    @Column(columnDefinition = "LONGTEXT")
    private String semanticAnalysis; // AI-generated semantic understanding

    @Column(columnDefinition = "LONGTEXT")
    private String visualDescription; // Natural language scene description

    private Double confidenceScore; // 0.0 to 1.0 - accuracy/quality score

    private String sourceDevice; // "microphone", "camera", "screenshot", "upload"

    private Long sourceGoalId; // Associated goal if applicable

    private String contextualTags; // Comma-separated tags for retrieval

    @Column(columnDefinition = "LONGTEXT")
    private String environmentState; // Screen content, app state, location, time

    @Builder.Default
    private Boolean isProcessed = false;

    @Builder.Default
    private Boolean isIndexed = false;

    @Column(nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();

    private LocalDateTime accessedAt;

    @Transient
    @Builder.Default
    private List<String> relatedMemoryIds = new ArrayList<>();

    /**
     * Mark this memory as processed by AI systems
     */
    public void markProcessed() {
        this.isProcessed = true;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Mark this memory as indexed for semantic search
     */
    public void markIndexed() {
        this.isIndexed = true;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Update access timestamp for recency tracking
     */
    public void recordAccess() {
        this.accessedAt = LocalDateTime.now();
    }

    /**
     * Get memory strength based on recency and confidence
     */
    public Double calculateMemoryStrength() {
        long ageMinutes = java.time.temporal.ChronoUnit.MINUTES.between(createdAt, LocalDateTime.now());
        double recencyDecay = Math.exp(-ageMinutes / 10080.0); // 1 week decay
        return (confidenceScore != null ? confidenceScore : 0.5) * (0.5 + 0.5 * recencyDecay);
    }
}

