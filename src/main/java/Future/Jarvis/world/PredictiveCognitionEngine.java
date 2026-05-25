package Future.Jarvis.world;

import Future.Jarvis.world.graph.UnifiedCognitiveWorldGraph;
import Future.Jarvis.world.model.TemporalEvent;
import Future.Jarvis.world.model.WorldPrediction;
import Future.Jarvis.world.model.WorldStateSnapshot;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class PredictiveCognitionEngine {

    private static final int MAX_PREDICTIONS = 5;

    public List<WorldPrediction> generatePredictions(WorldStateSnapshot snapshot,
                                                     UnifiedCognitiveWorldGraph graph,
                                                     List<TemporalEvent> timeline) {
        List<WorldPrediction> predictions = new ArrayList<>();
        Map<String, Object> state = snapshot.getWorldState();

        int activeGoals = intValue(state.get("activeGoalsCount"));
        int unprocessedEvents = intValue(state.get("unprocessedEventsCount"));
        double cognitiveLoad = doubleValue(state.get("cognitiveLoad"));
        int pendingTasks = intValue(state.getOrDefault("pendingTasksCount", 0));
        boolean nightActivity = timeline.stream().anyMatch(this::isNightEvent);

        if (activeGoals > 0 && (pendingTasks > 0 || unprocessedEvents > 0)) {
            predictions.add(new WorldPrediction(
                    "pred-next-action",
                    "Likely next action: execute pending high-priority tasks",
                    "next_30_minutes",
                    clamp(0.78 - (cognitiveLoad * 0.2)),
                    "Active goals and unresolved workload suggest near-term execution behavior.",
                    riskLabel(cognitiveLoad, unprocessedEvents),
                    List.of("activeGoals=" + activeGoals, "pendingTasks=" + pendingTasks, "events=" + unprocessedEvents)
            ));
        }

        if (unprocessedEvents > 10) {
            predictions.add(new WorldPrediction(
                    "pred-backlog-risk",
                    "Event-processing backlog likely to increase response latency",
                    "next_2_hours",
                    clamp(0.72 + Math.min(0.2, unprocessedEvents / 100.0)),
                    "High queue depth tends to slow planning and execution loops.",
                    "MEDIUM",
                    List.of("unprocessedEvents=" + unprocessedEvents)
            ));
        }

        if (cognitiveLoad > 0.7) {
            predictions.add(new WorldPrediction(
                    "pred-overload-risk",
                    "Autonomous execution reliability likely to degrade",
                    "next_1_hour",
                    clamp(0.74),
                    "Cognitive load above safe range correlates with reduced decision quality.",
                    "HIGH",
                    List.of("cognitiveLoad=" + cognitiveLoad)
            ));
        }

        if (nightActivity) {
            predictions.add(new WorldPrediction(
                    "pred-night-workflow",
                    "Night-session workflow likely to recur",
                    "next_24_hours",
                    0.66,
                    "Recent timeline includes late-night activity patterns.",
                    "LOW",
                    List.of("pattern=night_activity")
            ));
        }

        if (predictions.isEmpty()) {
            predictions.add(new WorldPrediction(
                    "pred-stable-state",
                    "System expected to remain stable with incremental updates",
                    "next_1_hour",
                    0.61,
                    "No strong anomaly or surge signal observed.",
                    "LOW",
                    List.of("stable=true")
            ));
        }

        return predictions.stream().limit(MAX_PREDICTIONS).toList();
    }

    private boolean isNightEvent(TemporalEvent event) {
        int hour = event.timestamp().getHour();
        return hour >= 22 || hour <= 3;
    }

    private int intValue(Object value) {
        if (value instanceof Number n) {
            return n.intValue();
        }
        return 0;
    }

    private double doubleValue(Object value) {
        if (value instanceof Number n) {
            return n.doubleValue();
        }
        return 0.0;
    }

    private double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    private String riskLabel(double cognitiveLoad, int unprocessedEvents) {
        if (cognitiveLoad > 0.8 || unprocessedEvents > 25) {
            return "HIGH";
        }
        if (cognitiveLoad > 0.6 || unprocessedEvents > 10) {
            return "MEDIUM";
        }
        return "LOW";
    }
}
