package Future.Jarvis.world.model;

import java.util.List;
import java.util.Map;

public record SimulationScenarioResult(
        String scenarioId,
        String strategyName,
        double successProbability,
        double riskScore,
        String projectedOutcome,
        List<String> assumptions,
        List<String> sideEffects,
        Map<String, Object> metrics
) {}
