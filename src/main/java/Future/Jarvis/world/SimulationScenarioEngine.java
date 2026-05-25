package Future.Jarvis.world;

import Future.Jarvis.world.model.SimulationScenarioResult;
import Future.Jarvis.world.model.WorldStateSnapshot;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class SimulationScenarioEngine {

    public List<SimulationScenarioResult> simulate(WorldStateSnapshot snapshot, List<String> strategyNames) {
        List<String> strategies = strategyNames == null || strategyNames.isEmpty()
                ? List.of("balanced_execution", "aggressive_parallelism", "risk_averse")
                : strategyNames;

        List<SimulationScenarioResult> results = new ArrayList<>();
        for (String strategy : strategies) {
            results.add(simulateStrategy(snapshot, strategy));
        }
        return results.stream()
                .sorted(Comparator.comparingDouble(SimulationScenarioResult::successProbability).reversed())
                .toList();
    }

    private SimulationScenarioResult simulateStrategy(WorldStateSnapshot snapshot, String strategyName) {
        Map<String, Object> state = snapshot.getWorldState();
        double cognitiveLoad = toDouble(state.get("cognitiveLoad"));
        int backlog = toInt(state.get("unprocessedEventsCount"));
        int activeGoals = toInt(state.get("activeGoalsCount"));

        double baseSuccess = 0.75 - (cognitiveLoad * 0.25) - Math.min(0.2, backlog / 100.0);
        double baseRisk = 0.2 + (cognitiveLoad * 0.35) + Math.min(0.3, backlog / 80.0);

        if ("aggressive_parallelism".equals(strategyName)) {
            baseSuccess -= 0.08;
            baseRisk += 0.15;
        } else if ("risk_averse".equals(strategyName)) {
            baseSuccess -= 0.03;
            baseRisk -= 0.08;
        } else if ("balanced_execution".equals(strategyName)) {
            baseSuccess += 0.04;
            baseRisk -= 0.04;
        }

        baseSuccess = clamp(baseSuccess);
        baseRisk = clamp(baseRisk);

        String outcome = outcomeLabel(baseSuccess, baseRisk, activeGoals);
        List<String> assumptions = List.of(
                "World state remains stable for short horizon",
                "No critical external interruptions",
                "Current confidence calibration remains valid"
        );
        List<String> sideEffects = estimateSideEffects(strategyName, baseRisk);

        Map<String, Object> metrics = new HashMap<>();
        metrics.put("activeGoals", activeGoals);
        metrics.put("backlog", backlog);
        metrics.put("cognitiveLoad", cognitiveLoad);

        return new SimulationScenarioResult(
                "sim-" + strategyName,
                strategyName,
                baseSuccess,
                baseRisk,
                outcome,
                assumptions,
                sideEffects,
                metrics
        );
    }

    private List<String> estimateSideEffects(String strategyName, double riskScore) {
        if ("aggressive_parallelism".equals(strategyName)) {
            return List.of("Higher context switching", "Potential increase in partial completions");
        }
        if ("risk_averse".equals(strategyName)) {
            return List.of("Lower throughput", "Higher predictability");
        }
        if (riskScore > 0.6) {
            return List.of("Execution instability possible", "Human confirmation recommended");
        }
        return List.of("Moderate throughput", "Manageable operational variance");
    }

    private String outcomeLabel(double success, double risk, int activeGoals) {
        if (success > 0.75 && risk < 0.4) {
            return "Likely successful progression across active goals";
        }
        if (risk > 0.65) {
            return "High variance outcome; prioritize safety-gated execution";
        }
        if (activeGoals == 0) {
            return "No active goal pressure; low impact scenario";
        }
        return "Moderate success probability with bounded risk";
    }

    private int toInt(Object value) {
        return value instanceof Number n ? n.intValue() : 0;
    }

    private double toDouble(Object value) {
        return value instanceof Number n ? n.doubleValue() : 0.0;
    }

    private double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
