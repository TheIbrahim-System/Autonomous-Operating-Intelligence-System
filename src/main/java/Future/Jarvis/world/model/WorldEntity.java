package Future.Jarvis.world.model;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

public class WorldEntity {

    private final String entityId;
    private final WorldEntityType type;
    private String label;
    private Map<String, Object> attributes;
    private double confidence;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public WorldEntity(String entityId, WorldEntityType type, String label,
                       Map<String, Object> attributes, double confidence) {
        this.entityId = entityId;
        this.type = type;
        this.label = label;
        this.attributes = new HashMap<>(attributes);
        this.confidence = confidence;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public void mergeAttributes(Map<String, Object> newAttributes) {
        this.attributes.putAll(newAttributes);
        this.updatedAt = LocalDateTime.now();
    }

    public String getEntityId() {
        return entityId;
    }

    public WorldEntityType getType() {
        return type;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
        this.updatedAt = LocalDateTime.now();
    }

    public Map<String, Object> getAttributes() {
        return new HashMap<>(attributes);
    }

    public void setAttributes(Map<String, Object> attributes) {
        this.attributes = new HashMap<>(attributes);
        this.updatedAt = LocalDateTime.now();
    }

    public double getConfidence() {
        return confidence;
    }

    public void setConfidence(double confidence) {
        this.confidence = confidence;
        this.updatedAt = LocalDateTime.now();
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
