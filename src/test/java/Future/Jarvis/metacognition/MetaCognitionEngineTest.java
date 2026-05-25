package Future.Jarvis.metacognition;

import Future.Jarvis.cognition.CognitiveEventBus;
import Future.Jarvis.cognition.GoalManagementService;
import Future.Jarvis.entities.CognitiveEvent;
import Future.Jarvis.entities.Goal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "jarvis.meta.enabled=true")
@ActiveProfiles("test")
class MetaCognitionEngineTest {

    @Autowired
    private GoalManagementService goalManagementService;

    @Autowired
    private CognitiveEventBus eventBus;

    @Autowired
    private MetaCognitionEngine metaCognitionEngine;

    @Test
    void runsIntrospectionCycleWithBoundedOutputs() {
        Long userId = Math.abs(System.nanoTime() % 1_000_000L) + 30_000L;

        goalManagementService.createGoal(
                userId,
                "Validate stage 8 introspection",
                "Ensure meta-cognitive cycle execution",
                Goal.GoalPriority.HIGH,
                LocalDateTime.now().plusDays(1)
        );

        eventBus.publishEvent(
                userId,
                CognitiveEvent.EventType.SYSTEM_EVENT,
                "Meta validation trigger",
                "system",
                null,
                Map.of("source", "test"),
                3
        );

        var snapshot = metaCognitionEngine.runIntrospectionCycle(userId, "test");
        assertNotNull(snapshot);
        assertNotNull(snapshot.qualityScorecard());
        assertNotNull(snapshot.healthStatus());
        assertNotNull(snapshot.optimizationResult());
        assertNotNull(snapshot.recoveryPlan());
        assertTrue(snapshot.qualityScorecard().overallConfidence() >= 0.0
                && snapshot.qualityScorecard().overallConfidence() <= 1.0);
        assertTrue(snapshot.qualityScorecard().uncertaintyEstimate() >= 0.0
                && snapshot.qualityScorecard().uncertaintyEstimate() <= 1.0);
        assertFalse(snapshot.explainability().isEmpty());
    }
}
