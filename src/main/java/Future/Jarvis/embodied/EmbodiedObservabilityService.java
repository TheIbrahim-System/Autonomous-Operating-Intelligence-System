package Future.Jarvis.embodied;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
public class EmbodiedObservabilityService {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public void logSensorFusion(Long userId, Object state) {
        Map<String, Object> payload = basePayload(userId);
        payload.put("state", state);
        log.info("EMBODIED_SENSOR_FUSION: {}", toJson(payload));
    }

    public void logSpatialModel(Long userId, Object snapshot) {
        Map<String, Object> payload = basePayload(userId);
        payload.put("spatialSnapshot", snapshot);
        log.info("EMBODIED_SPATIAL_MODEL: {}", toJson(payload));
    }

    public void logMotorPlan(Long userId, Object plan) {
        Map<String, Object> payload = basePayload(userId);
        payload.put("motorPlan", plan);
        log.info("EMBODIED_MOTOR_PLAN: {}", toJson(payload));
    }

    public void logSimulation(Long userId, Object simulation) {
        Map<String, Object> payload = basePayload(userId);
        payload.put("simulation", simulation);
        log.info("EMBODIED_SIMULATION: {}", toJson(payload));
    }

    public void logSafetyValidation(Long userId, Object safety) {
        Map<String, Object> payload = basePayload(userId);
        payload.put("safety", safety);
        log.info("EMBODIED_SAFETY_VALIDATION: {}", toJson(payload));
    }

    public void logExecution(Long userId, Object report) {
        Map<String, Object> payload = basePayload(userId);
        payload.put("execution", report);
        log.info("EMBODIED_EXECUTION: {}", toJson(payload));
    }

    public void logEmergencyStop(Long userId, String reason) {
        Map<String, Object> payload = basePayload(userId);
        payload.put("reason", reason);
        log.warn("EMBODIED_EMERGENCY_STOP: {}", toJson(payload));
    }

    private Map<String, Object> basePayload(Long userId) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("timestamp", LocalDateTime.now());
        payload.put("userId", userId);
        return payload;
    }

    private String toJson(Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (Exception ex) {
            return String.valueOf(payload);
        }
    }
}
