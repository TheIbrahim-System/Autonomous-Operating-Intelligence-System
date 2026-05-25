package Future.Jarvis.metacognition.model;

import java.time.LocalDateTime;
import java.util.Map;

public record CognitiveHealthStatus(
        double cognitiveWorkload,
        double eventQueuePressure,
        double agentUtilization,
        double memoryPressure,
        double worldComplexity,
        double perceptionLatencyRisk,
        int planningRecursionDepth,
        boolean runawayRisk,
        boolean reflectionLoopRisk,
        Map<String, Object> indicators,
        LocalDateTime measuredAt
) {}
