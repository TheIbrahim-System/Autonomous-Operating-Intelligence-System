package Future.Jarvis.embodied.model;

import java.time.LocalDateTime;
import java.util.Map;

public record SensorReading(
        String sensorId,
        String sensorType,
        String source,
        Map<String, Object> reading,
        double confidence,
        LocalDateTime capturedAt
) {}
