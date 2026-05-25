package Future.Jarvis.embodied.model;

import java.util.List;
import java.util.Map;

public record PhysicalSimulationResult(
        String scenarioId,
        boolean feasible,
        double collisionProbability,
        double failureProbability,
        double energyUsage,
        long projectedDurationMs,
        List<String> warnings,
        List<String> alternatives,
        Map<String, Object> metrics
) {}
