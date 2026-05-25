package Future.Jarvis.memory;

import java.time.Instant;
import java.util.Map;

/**
 * Enhanced memory entry with semantic information and metadata.
 * Supports different types of memory for advanced cognitive processing.
 */
public class CognitiveMemoryEntry {
    private final String userId;
    private final MemoryType type;
    private final String content;
    private final Map<String, Object> metadata;
    private final Instant createdAt;
    private final double relevanceScore; // For retrieval ranking

    public CognitiveMemoryEntry(String userId, MemoryType type, String content,
                               Map<String, Object> metadata, double relevanceScore) {
        this.userId = userId;
        this.type = type;
        this.content = content;
        this.metadata = metadata;
        this.createdAt = Instant.now();
        this.relevanceScore = relevanceScore;
    }

    // Getters
    public String getUserId() { return userId; }
    public MemoryType getType() { return type; }
    public String getContent() { return content; }
    public Map<String, Object> getMetadata() { return metadata; }
    public Instant getCreatedAt() { return createdAt; }
    public double getRelevanceScore() { return relevanceScore; }

    // Utility methods
    public boolean isExpired(long maxAgeSeconds) {
        return Instant.now().isAfter(createdAt.plusSeconds(maxAgeSeconds));
    }

    public String getRole() {
        return (String) metadata.getOrDefault("role", "system");
    }

    public String getSemanticKey() {
        return (String) metadata.getOrDefault("semanticKey", "");
    }
}
