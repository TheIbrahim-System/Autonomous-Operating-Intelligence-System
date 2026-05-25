package Future.Jarvis.world;

import Future.Jarvis.world.graph.UnifiedCognitiveWorldGraph;
import Future.Jarvis.world.model.WorldPrediction;
import Future.Jarvis.world.model.WorldStateSnapshot;
import Future.Jarvis.world.model.WorldValidationReport;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.*;

@Slf4j
@Service
public class WorldStateSafetyValidator {

    private static final int MAX_ENTITIES = 2000;
    private static final int MAX_RELATIONSHIPS = 6000;
    private static final int MAX_PREDICTIONS = 10;

    public WorldValidationReport validate(UnifiedCognitiveWorldGraph graph, WorldStateSnapshot snapshot) {
        List<String> warnings = new ArrayList<>();
        List<String> contradictions = new ArrayList<>();
        double confidenceScore = 1.0;

        if (graph.entityCount() > MAX_ENTITIES) {
            contradictions.add("Entity count exceeded safe limit");
            confidenceScore -= 0.4;
        }
        if (graph.relationshipCount() > MAX_RELATIONSHIPS) {
            contradictions.add("Relationship count exceeded safe limit");
            confidenceScore -= 0.4;
        }
        if (snapshot.getPredictions().size() > MAX_PREDICTIONS) {
            contradictions.add("Prediction output exceeded bounded limit");
            confidenceScore -= 0.2;
        }

        if (hasDependencyCycle(graph.dependencyAdjacency())) {
            contradictions.add("Dependency cycle detected in world graph");
            confidenceScore -= 0.3;
        }

        List<WorldPrediction> predictions = snapshot.getPredictions();
        if (predictions.isEmpty()) {
            warnings.add("No predictions generated for snapshot");
            confidenceScore -= 0.05;
        }
        if (predictions.stream().anyMatch(p -> p.confidence() < 0.0 || p.confidence() > 1.0)) {
            contradictions.add("Prediction confidence out of bounds");
            confidenceScore -= 0.2;
        }

        Object loadObj = snapshot.getWorldState().get("cognitiveLoad");
        if (loadObj instanceof Number number && number.doubleValue() > 0.85) {
            warnings.add("High cognitive load detected");
            confidenceScore -= 0.1;
        }

        boolean accepted = contradictions.isEmpty();
        return new WorldValidationReport(accepted, Math.max(0.0, confidenceScore), warnings, contradictions);
    }

    public Map<String, Integer> cleanupStaleState(UnifiedCognitiveWorldGraph graph) {
        int stalePruned = graph.pruneStale(Duration.ofHours(24));
        int danglingRemoved = graph.removeDanglingRelationships();
        Map<String, Integer> result = new HashMap<>();
        result.put("staleEntitiesPruned", stalePruned);
        result.put("danglingRelationshipsRemoved", danglingRemoved);
        return result;
    }

    private boolean hasDependencyCycle(Map<String, Set<String>> adjacency) {
        Set<String> visited = new HashSet<>();
        Set<String> recursionStack = new HashSet<>();

        for (String node : adjacency.keySet()) {
            if (detectCycle(node, adjacency, visited, recursionStack)) {
                log.warn("Cycle detected around node {}", node);
                return true;
            }
        }
        return false;
    }

    private boolean detectCycle(String node,
                                Map<String, Set<String>> adjacency,
                                Set<String> visited,
                                Set<String> recursionStack) {
        if (recursionStack.contains(node)) {
            return true;
        }
        if (visited.contains(node)) {
            return false;
        }

        visited.add(node);
        recursionStack.add(node);
        for (String next : adjacency.getOrDefault(node, Collections.emptySet())) {
            if (detectCycle(next, adjacency, visited, recursionStack)) {
                return true;
            }
        }
        recursionStack.remove(node);
        return false;
    }
}
