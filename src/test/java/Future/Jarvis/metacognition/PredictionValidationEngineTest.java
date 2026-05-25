package Future.Jarvis.metacognition;

import Future.Jarvis.world.model.WorldPrediction;
import Future.Jarvis.world.model.WorldStateSnapshot;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PredictionValidationEngineTest {

    @Test
    void validatesPredictionAccuracyWithinBounds() {
        PredictionValidationEngine engine = new PredictionValidationEngine();

        WorldStateSnapshot snapshot = new WorldStateSnapshot(
                1L,
                "test",
                Map.of(
                        "activeGoalsCount", 3,
                        "pendingTasksCount", 2,
                        "unprocessedEventsCount", 12
                ),
                10,
                15,
                List.of(
                        new WorldPrediction("p1", "Likely next action: execute pending high-priority tasks",
                                "next_30_minutes", 0.8, "reason", "MEDIUM", List.of()),
                        new WorldPrediction("p2", "Event-processing backlog likely to increase response latency",
                                "next_2_hours", 0.7, "reason", "MEDIUM", List.of())
                ),
                List.of(),
                0.8
        );

        var result = engine.validate(1L, snapshot);
        assertTrue(result.accuracy() >= 0.0 && result.accuracy() <= 1.0);
        assertTrue(result.calibrationGap() >= 0.0 && result.calibrationGap() <= 1.0);
        assertTrue(result.sampleSize() >= 2);
    }
}
