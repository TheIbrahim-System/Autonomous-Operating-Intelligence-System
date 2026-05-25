package Future.Jarvis.world;

import Future.Jarvis.world.graph.UnifiedCognitiveWorldGraph;
import Future.Jarvis.world.model.WorldEntityType;
import Future.Jarvis.world.model.WorldRelationshipType;
import Future.Jarvis.world.model.WorldStateSnapshot;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class WorldStateSafetyValidatorTest {

    @Test
    void detectsDependencyCycleContradiction() {
        UnifiedCognitiveWorldGraph graph = new UnifiedCognitiveWorldGraph();
        graph.upsertEntity("goal:1", WorldEntityType.GOAL, "Goal 1", Map.of(), 0.9);
        graph.upsertEntity("goal:2", WorldEntityType.GOAL, "Goal 2", Map.of(), 0.9);
        graph.upsertRelationship("goal:1", "goal:2", WorldRelationshipType.DEPENDS_ON, 0.9, Map.of());
        graph.upsertRelationship("goal:2", "goal:1", WorldRelationshipType.DEPENDS_ON, 0.9, Map.of());

        WorldStateSnapshot snapshot = new WorldStateSnapshot(
                1L,
                "test",
                Map.of("activeGoalsCount", 2, "cognitiveLoad", 0.3),
                graph.entityCount(),
                graph.relationshipCount(),
                List.of(),
                List.of(),
                0.8
        );

        WorldStateSafetyValidator validator = new WorldStateSafetyValidator();
        var report = validator.validate(graph, snapshot);

        assertFalse(report.accepted());
        assertTrue(report.contradictions().stream().anyMatch(c -> c.toLowerCase().contains("cycle")));
    }
}
