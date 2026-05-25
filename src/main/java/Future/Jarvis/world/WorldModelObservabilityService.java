package Future.Jarvis.world;

import Future.Jarvis.world.model.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class WorldModelObservabilityService {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public void logWorldStateEvolution(Long userId, WorldStateSnapshot snapshot) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("timestamp", LocalDateTime.now());
        payload.put("userId", userId);
        payload.put("trigger", snapshot.getUpdateTrigger());
        payload.put("entityCount", snapshot.getEntityCount());
        payload.put("relationshipCount", snapshot.getRelationshipCount());
        payload.put("confidence", snapshot.getConfidenceScore());
        log.info("WORLD_STATE_EVOLUTION: {}", toJson(payload));
    }

    public void logPredictionChain(Long userId, List<WorldPrediction> predictions) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("timestamp", LocalDateTime.now());
        payload.put("userId", userId);
        payload.put("predictionCount", predictions.size());
        payload.put("predictions", predictions);
        log.info("WORLD_PREDICTION_CHAIN: {}", toJson(payload));
    }

    public void logCausalReasoning(Long userId, List<CausalChain> chains) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("timestamp", LocalDateTime.now());
        payload.put("userId", userId);
        payload.put("chainCount", chains.size());
        payload.put("chains", chains);
        log.info("WORLD_CAUSAL_REASONING: {}", toJson(payload));
    }

    public void logTemporalReasoning(Long userId, List<TemporalEvent> timeline) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("timestamp", LocalDateTime.now());
        payload.put("userId", userId);
        payload.put("eventCount", timeline.size());
        log.info("WORLD_TEMPORAL_REASONING: {}", toJson(payload));
    }

    public void logSimulation(Long userId, List<SimulationScenarioResult> simulations) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("timestamp", LocalDateTime.now());
        payload.put("userId", userId);
        payload.put("scenarioCount", simulations.size());
        payload.put("simulations", simulations);
        log.info("WORLD_SIMULATION_RESULTS: {}", toJson(payload));
    }

    public void logAwarenessAlerts(Long userId, List<AwarenessAlert> alerts) {
        if (alerts.isEmpty()) {
            return;
        }
        Map<String, Object> payload = new HashMap<>();
        payload.put("timestamp", LocalDateTime.now());
        payload.put("userId", userId);
        payload.put("alertCount", alerts.size());
        payload.put("alerts", alerts);
        log.warn("WORLD_AWARENESS_ALERTS: {}", toJson(payload));
    }

    public void logValidation(Long userId, WorldValidationReport validation) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("timestamp", LocalDateTime.now());
        payload.put("userId", userId);
        payload.put("accepted", validation.accepted());
        payload.put("confidence", validation.confidenceScore());
        payload.put("warnings", validation.warnings());
        payload.put("contradictions", validation.contradictions());
        log.info("WORLD_VALIDATION: {}", toJson(payload));
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            return String.valueOf(value);
        }
    }
}
