package Future.Jarvis.embodied.model;

import java.time.LocalDateTime;
import java.util.Map;

public record TelemetryFrame(
        String frameId,
        String planId,
        String stepId,
        String deviceId,
        String status,
        Map<String, Object> metrics,
        LocalDateTime timestamp
) {}
