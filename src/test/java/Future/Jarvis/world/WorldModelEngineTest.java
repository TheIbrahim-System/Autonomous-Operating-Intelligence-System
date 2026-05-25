package Future.Jarvis.world;

import Future.Jarvis.cognition.CognitiveEventBus;
import Future.Jarvis.cognition.GoalManagementService;
import Future.Jarvis.entities.CognitiveEvent;
import Future.Jarvis.entities.Goal;
import Future.Jarvis.world.model.WorldStateSnapshot;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class WorldModelEngineTest {

    @Autowired
    private GoalManagementService goalManagementService;

    @Autowired
    private CognitiveEventBus eventBus;

    @Autowired
    private WorldModelEngine worldModelEngine;

    @Test
    void refreshWorldStateBuildsGraphPredictionsAndCausality() {
        Long userId = Math.abs(System.nanoTime() % 1_000_000L) + 10_000L;

        Goal goal = goalManagementService.createGoal(
                userId,
                "Finish distributed cognition audit",
                "Validate and execute world model upgrade",
                Goal.GoalPriority.CRITICAL,
                LocalDateTime.now().plusDays(2)
        );

        eventBus.publishEvent(
                userId,
                CognitiveEvent.EventType.GOAL_CREATED,
                "Goal created for stage validation",
                "goal",
                goal.getId(),
                Map.of("goalId", goal.getId()),
                5
        );

        WorldStateSnapshot snapshot = worldModelEngine.refreshWorldState(
                userId, "test_refresh", Map.of("stage", "stage7"));

        assertNotNull(snapshot);
        assertTrue(snapshot.getEntityCount() > 0);
        assertTrue(snapshot.getRelationshipCount() > 0);
        assertFalse(snapshot.getPredictions().isEmpty());
        assertFalse(snapshot.getCausalChains().isEmpty());
        assertTrue(snapshot.getConfidenceScore() > 0.0);
        assertEquals("test_refresh", snapshot.getUpdateTrigger());
    }

    @Test
    void simulationAndHistoryStayBoundedAndAvailable() {
        Long userId = Math.abs(System.nanoTime() % 1_000_000L) + 20_000L;

        goalManagementService.createGoal(
                userId,
                "Prepare model benchmarking",
                "Run performance profile with bounded execution",
                Goal.GoalPriority.HIGH,
                LocalDateTime.now().plusDays(1)
        );

        eventBus.publishEvent(
                userId,
                CognitiveEvent.EventType.MEMORY_UPDATE,
                "Memory pressure increased",
                "memory",
                null,
                Map.of("pressure", "medium"),
                4
        );

        worldModelEngine.refreshWorldState(userId, "test_first", Map.of());
        worldModelEngine.refreshWorldState(userId, "test_second", Map.of());

        var history = worldModelEngine.getHistory(userId, 10);
        assertTrue(history.size() >= 2);

        var simulations = worldModelEngine.simulate(
                userId,
                java.util.List.of("balanced_execution", "aggressive_parallelism", "risk_averse")
        );
        assertEquals(3, simulations.size());
        assertTrue(simulations.stream().allMatch(s -> s.successProbability() >= 0.0 && s.successProbability() <= 1.0));
        assertTrue(simulations.stream().allMatch(s -> s.riskScore() >= 0.0 && s.riskScore() <= 1.0));

        var validation = worldModelEngine.validate(userId);
        assertTrue(validation.confidenceScore() >= 0.0 && validation.confidenceScore() <= 1.0);
    }
}
