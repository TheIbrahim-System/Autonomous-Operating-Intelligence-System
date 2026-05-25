package Future.Jarvis.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Multimodal Context Entity - Fuses multiple modalities into unified cognitive context
 * Bridges text, voice, visual, and environmental understanding
 */
@Entity
@Table(name = "multimodal_contexts", indexes = {
        @Index(name = "idx_user_id_mc", columnList = "user_id"),
        @Index(name = "idx_fusion_type", columnList = "fusion_type"),
        @Index(name = "idx_created_at_mc", columnList = "created_at")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MultimodalContext {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String userId;

    @Column(nullable = false)
    private String fusionType; // VOICE_TO_TEXT, IMAGE_TO_INSIGHT, SCREEN_UNDERSTANDING, FULL_FUSION

    @ElementCollection
    @CollectionTable(name = "multimodal_context_modalities", joinColumns = @JoinColumn(name = "context_id"))
    @Column(name = "modality")
    @Builder.Default
    private Set<String> includedModalities = new HashSet<>(); // TEXT, VOICE, VISUAL, etc

    @Column(columnDefinition = "LONGTEXT")
    private String unifiedUnderstanding; // AI-synthesized understanding across all modalities

    @Column(columnDefinition = "LONGTEXT")
    private String inconsistencyAnalysis; // Where modalities contradict or complement

    @Column(columnDefinition = "LONGTEXT")
    private String priorityRanking; // Which modality was most informative

    private Double overallConfidence; // Combined confidence across all modalities

    @Column(columnDefinition = "LONGTEXT")
    private String voiceTranscription; // If voice included

    @Column(columnDefinition = "LONGTEXT")
    private String voiceMetadata; // Speaker, emotion, tone, language, duration

    @Column(columnDefinition = "LONGBLOB")
    private byte[] imageData; // If visual included

    @Column(columnDefinition = "LONGTEXT")
    private String imageAnalysis; // Objects, text, scenes detected

    @Column(columnDefinition = "LONGTEXT")
    private String screenContent; // If screen/screenshot included

    @Column(columnDefinition = "LONGTEXT")
    private String environmentalState; // Current device/app/location context

    @Column(columnDefinition = "LONGTEXT")
    private String suggestedResponses; // AI suggestions based on multimodal understanding

    private Long associatedGoalId; // Primary goal this context relates to

    private Long primaryPerceptualMemoryId; // Main source memory

    @ElementCollection
    @CollectionTable(name = "multimodal_context_related_memories", joinColumns = @JoinColumn(name = "context_id"))
    @Column(name = "memory_id")
    @Builder.Default
    private Set<Long> relatedPerceptualMemoryIds = new HashSet<>();

    @Column(nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime expiredAt; // Context may expire

    /**
     * Check if context is still valid
     */
    public Boolean isValid() {
        return expiredAt == null || LocalDateTime.now().isBefore(expiredAt);
    }

    /**
     * Get combined understanding across all modalities
     */
    public String getMultimodalInsight() {
        return unifiedUnderstanding;
    }

    /**
     * Calculate context richness based on modality count
     */
    public Integer getRichness() {
        return includedModalities.size();
    }

    /**
     * Expire this context after a certain time
     */
    public void expireAfter(int durationMinutes) {
        this.expiredAt = LocalDateTime.now().plusMinutes(durationMinutes);
    }
}

