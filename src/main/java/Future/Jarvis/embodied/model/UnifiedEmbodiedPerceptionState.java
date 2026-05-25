package Future.Jarvis.embodied.model;

import java.time.LocalDateTime;
import java.util.List;

public record UnifiedEmbodiedPerceptionState(
        String stateId,
        List<SensorReading> readings,
        List<String> anomalies,
        double confidence,
        long ingestionLatencyMs,
        LocalDateTime capturedAt
) {}
