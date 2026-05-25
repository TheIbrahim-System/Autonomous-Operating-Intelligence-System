package Future.Jarvis.world;

import Future.Jarvis.cognition.InternalStateModel;
import Future.Jarvis.entities.CognitiveEvent;
import Future.Jarvis.entities.EnvironmentalEvent;
import Future.Jarvis.entities.Goal;
import Future.Jarvis.entities.MultimodalContext;
import Future.Jarvis.entities.Tasks;
import Future.Jarvis.memory.CognitiveMemoryService;
import Future.Jarvis.repositories.*;
import Future.Jarvis.world.graph.UnifiedCognitiveWorldGraph;
import Future.Jarvis.world.model.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

@Slf4j
@Service
@RequiredArgsConstructor
public class WorldModelEngine {

    private final GoalRepository goalRepository;
    private final TaskRepository taskRepository;
    private final CognitiveEventRepository cognitiveEventRepository;
    private final MultimodalContextRepository multimodalContextRepository;
    private final EnvironmentalEventRepository environmentalEventRepository;
    private final InternalStateModel internalStateModel;
    private final CognitiveMemoryService cognitiveMemoryService;

    private final TemporalIntelligenceEngine temporalIntelligenceEngine;
    private final PredictiveCognitionEngine predictiveCognitionEngine;
    private final CausalReasoningEngine causalReasoningEngine;
    private final SimulationScenarioEngine simulationScenarioEngine;
    private final WorldStateSafetyValidator safetyValidator;
    private final WorldModelObservabilityService observabilityService;

    private final Map<Long, UserWorldContext> contexts = new ConcurrentHashMap<>();

    private static final int MAX_HISTORY = 100;
    private static final int MAX_EVENTS = 80;
    private static final int MAX_PERCEPTION_EVENTS = 80;
    private static final int MAX_CONTEXTS = 40;

    public WorldStateSnapshot refreshWorldState(Long userId, String trigger, Map<String, Object> signal) {
        UserWorldContext context = contexts.computeIfAbsent(userId, ignored -> new UserWorldContext());
        context.lock.lock();
        try {
            List<Goal> goals = goalRepository.findByUserId(userId);
            List<Tasks> tasks = taskRepository.findByUserId(userId);
            List<CognitiveEvent> cognitiveEvents = cognitiveEventRepository.findByUserIdOrderByCreatedAtDesc(userId)
                    .stream().limit(MAX_EVENTS).toList();
            List<EnvironmentalEvent> environmentalEvents = environmentalEventRepository.findByUserId(userId.toString())
                    .stream().limit(MAX_PERCEPTION_EVENTS).toList();
            List<MultimodalContext> multimodalContexts = multimodalContextRepository.findByUserId(userId.toString())
                    .stream().limit(MAX_CONTEXTS).toList();

            Map<String, Object> state = new HashMap<>(internalStateModel.getStateSnapshot(userId));
            enrichWorldState(state, goals, tasks, cognitiveEvents, environmentalEvents, trigger, signal);

            UnifiedCognitiveWorldGraph graph = buildGraph(userId, goals, tasks, cognitiveEvents, environmentalEvents, multimodalContexts);
            List<TemporalEvent> timeline = temporalIntelligenceEngine.buildTimeline(goals, cognitiveEvents, environmentalEvents);
            Map<String, Object> temporalSignals = temporalIntelligenceEngine.analyzeTemporalPatterns(timeline);
            state.putAll(temporalSignals);

            WorldStateSnapshot baseline = new WorldStateSnapshot(
                    userId,
                    trigger,
                    state,
                    graph.entityCount(),
                    graph.relationshipCount(),
                    List.of(),
                    List.of(),
                    0.7
            );

            List<WorldPrediction> predictions = predictiveCognitionEngine.generatePredictions(baseline, graph, timeline);
            List<CausalChain> causalChains = causalReasoningEngine.inferCausalChains(baseline, temporalSignals);

            WorldStateSnapshot enriched = new WorldStateSnapshot(
                    userId,
                    trigger,
                    state,
                    graph.entityCount(),
                    graph.relationshipCount(),
                    predictions,
                    causalChains,
                    estimateSnapshotConfidence(state, predictions, causalChains)
            );

            WorldValidationReport validation = safetyValidator.validate(graph, enriched);
            observabilityService.logValidation(userId, validation);
            if (!validation.accepted()) {
                state.put("safeMode", true);
                state.put("validationContradictions", validation.contradictions());
            }

            safetyValidator.cleanupStaleState(graph);

            WorldStateSnapshot finalSnapshot = new WorldStateSnapshot(
                    userId,
                    trigger,
                    state,
                    graph.entityCount(),
                    graph.relationshipCount(),
                    predictions,
                    causalChains,
                    validation.confidenceScore()
            );

            context.graph = graph;
            context.latestPredictions = predictions;
            context.latestCausalChains = causalChains;
            context.lastTimeline = timeline;
            context.lastSnapshot = finalSnapshot;
            appendHistory(context.history, finalSnapshot);

            persistWorldSummary(userId, finalSnapshot, validation);

            observabilityService.logWorldStateEvolution(userId, finalSnapshot);
            observabilityService.logPredictionChain(userId, predictions);
            observabilityService.logCausalReasoning(userId, causalChains);
            observabilityService.logTemporalReasoning(userId, timeline);

            return finalSnapshot;
        } finally {
            context.lock.unlock();
        }
    }

    public WorldStateSnapshot getCurrentSnapshot(Long userId) {
        UserWorldContext context = contexts.get(userId);
        if (context == null || context.lastSnapshot == null) {
            return refreshWorldState(userId, "on_demand_initialization", Map.of());
        }
        return context.lastSnapshot;
    }

    public List<WorldStateSnapshot> getHistory(Long userId, int limit) {
        UserWorldContext context = contexts.get(userId);
        if (context == null) {
            return List.of();
        }
        List<WorldStateSnapshot> snapshots = new ArrayList<>(context.history);
        Collections.reverse(snapshots);
        return snapshots.stream().limit(Math.max(1, limit)).toList();
    }

    public Map<String, Object> getWorldGraph(Long userId) {
        UserWorldContext context = contexts.get(userId);
        if (context == null || context.graph == null) {
            refreshWorldState(userId, "graph_query", Map.of());
            context = contexts.get(userId);
        }
        Map<String, Object> response = new HashMap<>();
        response.put("entityCount", context.graph.entityCount());
        response.put("relationshipCount", context.graph.relationshipCount());
        response.put("entities", context.graph.entitiesView());
        response.put("relationships", context.graph.relationshipsView());
        return response;
    }

    public List<WorldPrediction> getPredictions(Long userId) {
        return List.copyOf(getOrCreateContext(userId).latestPredictions);
    }

    public List<CausalChain> getCausalChains(Long userId) {
        return List.copyOf(getOrCreateContext(userId).latestCausalChains);
    }

    public List<SimulationScenarioResult> simulate(Long userId, List<String> strategies) {
        WorldStateSnapshot snapshot = getCurrentSnapshot(userId);
        List<SimulationScenarioResult> simulations = simulationScenarioEngine.simulate(snapshot, strategies);
        observabilityService.logSimulation(userId, simulations);
        return simulations;
    }

    public WorldValidationReport validate(Long userId) {
        UserWorldContext context = getOrCreateContext(userId);
        if (context.lastSnapshot == null || context.graph == null) {
            refreshWorldState(userId, "validation_request", Map.of());
        }
        return safetyValidator.validate(context.graph, context.lastSnapshot);
    }

    public Map<String, Object> diagnostics(Long userId) {
        UserWorldContext context = getOrCreateContext(userId);
        Map<String, Object> output = new HashMap<>();
        output.put("historySize", context.history.size());
        output.put("latestPredictionCount", context.latestPredictions.size());
        output.put("latestCausalChainCount", context.latestCausalChains.size());
        output.put("timelineSize", context.lastTimeline.size());
        output.put("lastUpdatedAt", context.lastSnapshot != null ? context.lastSnapshot.getCapturedAt() : null);
        return output;
    }

    private UserWorldContext getOrCreateContext(Long userId) {
        return contexts.computeIfAbsent(userId, ignored -> new UserWorldContext());
    }

    private void enrichWorldState(Map<String, Object> state,
                                  List<Goal> goals,
                                  List<Tasks> tasks,
                                  List<CognitiveEvent> cognitiveEvents,
                                  List<EnvironmentalEvent> environmentalEvents,
                                  String trigger,
                                  Map<String, Object> signal) {
        int activeGoals = (int) goals.stream().filter(goal -> goal.getStatus() == Goal.GoalStatus.ACTIVE).count();
        int completedGoals = (int) goals.stream().filter(goal -> goal.getStatus() == Goal.GoalStatus.COMPLETED).count();
        int failedGoals = (int) goals.stream().filter(goal -> goal.getStatus() == Goal.GoalStatus.FAILED).count();
        int pendingTasks = (int) tasks.stream().filter(task -> !task.isCompleted()).count();
        int completedTasks = (int) tasks.stream().filter(Tasks::isCompleted).count();
        int stalledGoals = (int) goals.stream()
                .filter(goal -> goal.getStatus() == Goal.GoalStatus.ACTIVE)
                .filter(goal -> goal.getLastExecutedAt() == null
                        || goal.getLastExecutedAt().isBefore(LocalDateTime.now().minusHours(12)))
                .count();

        state.put("activeGoalsCount", activeGoals);
        state.put("completedGoalsCount", completedGoals);
        state.put("failedGoalsCount", failedGoals);
        state.put("pendingTasksCount", pendingTasks);
        state.put("completedTasksCount", completedTasks);
        state.put("stalledGoalsCount", stalledGoals);
        state.put("unprocessedEventsCount", cognitiveEvents.stream().filter(event -> !event.getProcessed()).count());
        state.put("recentPerceptionEventsCount", environmentalEvents.size());
        state.put("trigger", trigger);
        state.put("signal", signal);
    }

    private UnifiedCognitiveWorldGraph buildGraph(Long userId,
                                                  List<Goal> goals,
                                                  List<Tasks> tasks,
                                                  List<CognitiveEvent> cognitiveEvents,
                                                  List<EnvironmentalEvent> environmentalEvents,
                                                  List<MultimodalContext> multimodalContexts) {
        UnifiedCognitiveWorldGraph graph = new UnifiedCognitiveWorldGraph();

        String userEntityId = "user:" + userId;
        graph.upsertEntity(userEntityId, WorldEntityType.USER, "User " + userId, Map.of("userId", userId), 1.0);

        for (Goal goal : goals) {
            String goalId = "goal:" + goal.getId();
            graph.upsertEntity(goalId, WorldEntityType.GOAL, goal.getObjective(), Map.of(
                    "status", goal.getStatus().name(),
                    "priority", goal.getPriority().name(),
                    "progress", goal.getProgressPercentage(),
                    "confidence", goal.getConfidenceScore() != null ? goal.getConfidenceScore() : 0.5
            ), 0.92);
            graph.upsertRelationship(userEntityId, goalId, WorldRelationshipType.OWNS, 1.0, Map.of());

            if (goal.getDependencyGoalIds() != null && !goal.getDependencyGoalIds().isBlank()) {
                Arrays.stream(goal.getDependencyGoalIds().split(","))
                        .map(String::trim)
                        .filter(dep -> !dep.isBlank())
                        .forEach(dep -> {
                            String dependencyGoalId = "goal:" + dep;
                            graph.upsertRelationship(goalId, dependencyGoalId, WorldRelationshipType.DEPENDS_ON, 0.9, Map.of());
                        });
            }
        }

        for (Tasks task : tasks) {
            String taskEntityId = "task:" + task.getId();
            graph.upsertEntity(taskEntityId, WorldEntityType.TASK, task.getTitle(), Map.of(
                    "completed", task.isCompleted(),
                    "description", task.getDescription()
            ), 0.88);
            graph.upsertRelationship(userEntityId, taskEntityId, WorldRelationshipType.OWNS, 1.0, Map.of());
        }

        for (CognitiveEvent event : cognitiveEvents) {
            String eventId = "event:cognitive:" + event.getId();
            graph.upsertEntity(eventId, WorldEntityType.EVENT, event.getEventName(), Map.of(
                    "type", event.getEventType().name(),
                    "priority", event.getPriority(),
                    "processed", event.getProcessed()
            ), 0.84);
            graph.upsertRelationship(userEntityId, eventId, WorldRelationshipType.INTERACTED_WITH, 0.7, Map.of());
        }

        for (EnvironmentalEvent event : environmentalEvents) {
            String eventId = "event:environment:" + event.getId();
            graph.upsertEntity(eventId, WorldEntityType.PERCEPTION, event.getEventType(), Map.of(
                    "sourceApp", event.getSourceApplication() != null ? event.getSourceApplication() : "unknown",
                    "intensity", event.getIntensity() != null ? event.getIntensity() : 0.5,
                    "requiresImmediateAttention", event.getRequiresImmediateAttention()
            ), 0.81);
            graph.upsertRelationship(userEntityId, eventId, WorldRelationshipType.INTERACTED_WITH, 0.65, Map.of());
        }

        for (MultimodalContext context : multimodalContexts) {
            String contextId = "context:" + context.getId();
            graph.upsertEntity(contextId, WorldEntityType.CONVERSATION, context.getFusionType(), Map.of(
                    "confidence", context.getOverallConfidence() != null ? context.getOverallConfidence() : 0.5,
                    "modalities", context.getIncludedModalities().size(),
                    "associatedGoalId", context.getAssociatedGoalId()
            ), 0.78);
            graph.upsertRelationship(userEntityId, contextId, WorldRelationshipType.ASSOCIATED_WITH, 0.7, Map.of());

            if (context.getAssociatedGoalId() != null) {
                graph.upsertRelationship(contextId, "goal:" + context.getAssociatedGoalId(),
                        WorldRelationshipType.TARGETS, 0.73, Map.of());
            }
        }

        return graph;
    }

    private double estimateSnapshotConfidence(Map<String, Object> state,
                                              List<WorldPrediction> predictions,
                                              List<CausalChain> causalChains) {
        double confidence = 0.55;
        int activeGoals = toInt(state.get("activeGoalsCount"));
        int recentPerceptionEvents = toInt(state.get("recentPerceptionEventsCount"));
        int pendingTasks = toInt(state.get("pendingTasksCount"));

        if (activeGoals > 0) {
            confidence += 0.1;
        }
        if (recentPerceptionEvents > 0) {
            confidence += 0.1;
        }
        if (pendingTasks > 0) {
            confidence += 0.05;
        }
        confidence += Math.min(0.1, predictions.size() * 0.02);
        confidence += Math.min(0.1, causalChains.size() * 0.02);
        return Math.min(1.0, confidence);
    }

    private void appendHistory(Deque<WorldStateSnapshot> history, WorldStateSnapshot snapshot) {
        history.addLast(snapshot);
        while (history.size() > MAX_HISTORY) {
            history.removeFirst();
        }
    }

    private void persistWorldSummary(Long userId, WorldStateSnapshot snapshot, WorldValidationReport validation) {
        Map<String, Object> metadata = Map.of(
                "type", "world_state_summary",
                "confidence", snapshot.getConfidenceScore(),
                "accepted", validation.accepted(),
                "capturedAt", snapshot.getCapturedAt().toString()
        );
        String content = "World snapshot trigger=" + snapshot.getUpdateTrigger()
                + ", entities=" + snapshot.getEntityCount()
                + ", relationships=" + snapshot.getRelationshipCount()
                + ", predictions=" + snapshot.getPredictions().size();
        cognitiveMemoryService.storeLongTerm(String.valueOf(userId), content, metadata);
    }

    private int toInt(Object value) {
        if (value instanceof Number n) {
            return n.intValue();
        }
        return 0;
    }

    private static class UserWorldContext {
        private final ReentrantLock lock = new ReentrantLock();
        private final Deque<WorldStateSnapshot> history = new ArrayDeque<>();
        private UnifiedCognitiveWorldGraph graph = new UnifiedCognitiveWorldGraph();
        private List<WorldPrediction> latestPredictions = List.of();
        private List<CausalChain> latestCausalChains = List.of();
        private List<TemporalEvent> lastTimeline = List.of();
        private WorldStateSnapshot lastSnapshot;
    }
}
