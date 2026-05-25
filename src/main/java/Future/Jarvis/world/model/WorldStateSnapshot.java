package Future.Jarvis.world.model;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class WorldStateSnapshot {

    private final Long userId;
    private final String updateTrigger;
    private final LocalDateTime capturedAt;
    private final Map<String, Object> worldState;
    private final int entityCount;
    private final int relationshipCount;
    private final List<WorldPrediction> predictions;
    private final List<CausalChain> causalChains;
    private final double confidenceScore;

    public WorldStateSnapshot(Long userId,
                              String updateTrigger,
                              Map<String, Object> worldState,
                              int entityCount,
                              int relationshipCount,
                              List<WorldPrediction> predictions,
                              List<CausalChain> causalChains,
                              double confidenceScore) {
        this.userId = userId;
        this.updateTrigger = updateTrigger;
        this.capturedAt = LocalDateTime.now();
        this.worldState = new HashMap<>(worldState);
        this.entityCount = entityCount;
        this.relationshipCount = relationshipCount;
        this.predictions = List.copyOf(predictions);
        this.causalChains = List.copyOf(causalChains);
        this.confidenceScore = confidenceScore;
    }

    public Long getUserId() {
        return userId;
    }

    public String getUpdateTrigger() {
        return updateTrigger;
    }

    public LocalDateTime getCapturedAt() {
        return capturedAt;
    }

    public Map<String, Object> getWorldState() {
        return new HashMap<>(worldState);
    }

    public int getEntityCount() {
        return entityCount;
    }

    public int getRelationshipCount() {
        return relationshipCount;
    }

    public List<WorldPrediction> getPredictions() {
        return predictions;
    }

    public List<CausalChain> getCausalChains() {
        return causalChains;
    }

    public double getConfidenceScore() {
        return confidenceScore;
    }
}
