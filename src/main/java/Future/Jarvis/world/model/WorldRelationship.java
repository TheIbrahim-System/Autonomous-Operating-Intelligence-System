package Future.Jarvis.world.model;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

public class WorldRelationship {

    private final String sourceEntityId;
    private final String targetEntityId;
    private final WorldRelationshipType relationshipType;
    private final double weight;
    private final LocalDateTime createdAt;
    private final Map<String, Object> metadata;

    public WorldRelationship(String sourceEntityId,
                             String targetEntityId,
                             WorldRelationshipType relationshipType,
                             double weight,
                             Map<String, Object> metadata) {
        this.sourceEntityId = sourceEntityId;
        this.targetEntityId = targetEntityId;
        this.relationshipType = relationshipType;
        this.weight = weight;
        this.createdAt = LocalDateTime.now();
        this.metadata = new HashMap<>(metadata);
    }

    public String key() {
        return sourceEntityId + "|" + relationshipType + "|" + targetEntityId;
    }

    public String getSourceEntityId() {
        return sourceEntityId;
    }

    public String getTargetEntityId() {
        return targetEntityId;
    }

    public WorldRelationshipType getRelationshipType() {
        return relationshipType;
    }

    public double getWeight() {
        return weight;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public Map<String, Object> getMetadata() {
        return new HashMap<>(metadata);
    }
}
