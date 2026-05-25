package Future.Jarvis.metacognition;

import Future.Jarvis.metacognition.model.MetaCognitiveSnapshot;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
public class MetaCognitiveObservabilityService {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public void logIntrospectionCycle(Long userId, MetaCognitiveSnapshot snapshot) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("timestamp", LocalDateTime.now());
        payload.put("userId", userId);
        payload.put("trigger", snapshot.trigger());
        payload.put("reasoningMode", snapshot.reasoningMode());
        payload.put("confidence", snapshot.qualityScorecard().overallConfidence());
        payload.put("uncertainty", snapshot.qualityScorecard().uncertaintyEstimate());
        payload.put("optimized", snapshot.optimizationResult().optimized());
        payload.put("recoveryRequired", snapshot.recoveryPlan().recoveryRequired());
        log.info("META_INTROSPECTION_CYCLE: {}", toJson(payload));
    }

    public void logOptimizationEvent(Long userId, Object optimizationResult) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("timestamp", LocalDateTime.now());
        payload.put("userId", userId);
        payload.put("details", optimizationResult);
        log.info("META_OPTIMIZATION_EVENT: {}", toJson(payload));
    }

    public void logFailureRecovery(Long userId, Object recoveryPlan) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("timestamp", LocalDateTime.now());
        payload.put("userId", userId);
        payload.put("details", recoveryPlan);
        log.warn("META_FAILURE_RECOVERY: {}", toJson(payload));
    }

    public void logHealthStatus(Long userId, Object health) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("timestamp", LocalDateTime.now());
        payload.put("userId", userId);
        payload.put("health", health);
        log.debug("META_HEALTH_STATUS: {}", toJson(payload));
    }

    private String toJson(Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (Exception e) {
            return String.valueOf(payload);
        }
    }
}
