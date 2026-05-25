package Future.Jarvis.cognition;

import Future.Jarvis.entities.CognitiveEvent;
import Future.Jarvis.entities.Goal;
import Future.Jarvis.memory.CognitiveMemoryService;
import Future.Jarvis.metacognition.MetaCognitionEngine;
import Future.Jarvis.services.AgentService;
import Future.Jarvis.world.WorldModelEngine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Cognitive Loop Engine for Stage 4: Core Autonomous Cognition Loop
 * Implements: Observe → Analyze → Plan → Execute → Reflect → Learn
 *
 * This is the central engine that orchestrates all cognitive processes.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CognitiveLoopEngine {

    private final GoalManagementService goalService;
    private final CognitiveEventBus eventBus;
    private final InternalStateModel stateModel;
    private final ReflectiveReasoningEngine reflectionEngine;
    private final PlanningEngine planningEngine;
    private final AutonomousExecutionEngine executionEngine;
    private final CognitiveObservabilityService observabilityService;
    private final CognitiveMemoryService memoryService;
    private final WorldModelEngine worldModelEngine;
    private final MetaCognitionEngine metaCognitionEngine;

    /**
     * Main cognitive loop - runs periodically to drive autonomous cognition
     * This is triggered on a schedule for each active user in the system
     */
    @Scheduled(fixedDelay = 30000, initialDelay = 10000) // Every 30 seconds
    public void runCognitiveCycle() {
        log.debug("Cognitive loop cycle started");

        // In production, this would iterate over all active users
        // For now, we demonstrate with a sample approach
        // getAllActiveUsers().forEach(userId -> executeCognitiveCycleForUser(userId));
    }

    /**
     * Execute one complete cognitive cycle for a user
     */
    public CognitiveCycleResult executeCognitiveCycleForUser(String userId) {
        log.info("=== COGNITIVE CYCLE START for user {} ===", userId);

        CognitiveCycleResult result = new CognitiveCycleResult();
        result.setUserId(userId);
        result.setStartTime(LocalDateTime.now());
        long userId_long = Long.parseLong(userId);

        try {
            // ============================================
            // PHASE 1: OBSERVATION
            // ============================================
            log.info("PHASE 1: OBSERVATION");
            ObservationData observations = observeSystemState(userId);
            result.setObservations(observations);
            worldModelEngine.refreshWorldState(userId_long, "cognitive_loop_observation", Map.of(
                    "activeGoals", observations.getActiveGoalsCount(),
                    "unprocessedEvents", observations.getUnprocessedEventsCount()
            ));

            // ============================================
            // PHASE 2: ANALYSIS
            // ============================================
            log.info("PHASE 2: ANALYSIS");
            AnalysisData analysis = analyzeObservations(userId, observations);
            result.setAnalysis(analysis);

            // ============================================
            // PHASE 3: PLANNING
            // ============================================
            log.info("PHASE 3: PLANNING");
            PlanningData planning = createExecutionPlans(userId, analysis);
            result.setPlanning(planning);

            // ============================================
            // PHASE 4: EXECUTION
            // ============================================
            log.info("PHASE 4: EXECUTION");
            ExecutionData execution = executeAutonomousActions(userId, planning);
            result.setExecution(execution);

            // ============================================
            // PHASE 5: REFLECTION
            // ============================================
            log.info("PHASE 5: REFLECTION");
            ReflectionData reflection = performReflection(userId, execution);
            result.setReflection(reflection);

            // ============================================
            // PHASE 6: LEARNING
            // ============================================
            log.info("PHASE 6: LEARNING");
            learningPhase(userId, reflection);
            result.setLearningOccurred(true);

            // Update state
            stateModel.updateCognitiveLoad(userId_long);
            stateModel.recordCognitiveCycleCompletion(userId_long, true);

            result.setStatus("SUCCESS");
            observabilityService.logCognitiveCycle(userId_long, convertToMap(result));
            worldModelEngine.refreshWorldState(userId_long, "cognitive_loop_complete", Map.of(
                    "status", "SUCCESS",
                    "executedGoals", execution.getExecutedGoals().size()
            ));
            metaCognitionEngine.runIntrospectionCycle(userId_long, "cognitive_cycle_success");

        } catch (Exception e) {
            log.error("Error in cognitive cycle for user {}: {}", userId, e.getMessage(), e);
            result.setStatus("ERROR");
            result.setError(e.getMessage());

            stateModel.recordCognitiveCycleCompletion(userId_long, false);
            observabilityService.logCognitiveError(userId_long, "COGNITIVE_CYCLE", e.getMessage(), e);
            metaCognitionEngine.runIntrospectionCycle(userId_long, "cognitive_cycle_error");
        }

        result.setEndTime(LocalDateTime.now());
        log.info("=== COGNITIVE CYCLE END for user {} (Status: {}) ===", userId, result.getStatus());

        return result;
    }

    /**
     * PHASE 1: OBSERVATION - Gather current system state
     */
    private ObservationData observeSystemState(String userId) {
        log.debug("OBSERVE: Gathering current state");
        long userId_long = Long.parseLong(userId);

        ObservationData data = new ObservationData();
        data.setObservedAt(LocalDateTime.now());

        // Observe active goals
        List<Goal> activeGoals = goalService.getActiveGoals(userId_long);
        data.setActiveGoalsCount(activeGoals.size());
        data.setActiveGoals(activeGoals);

        // Observe pending events
        List<CognitiveEvent> pendingEvents = eventBus.getUnprocessedEvents(userId_long);
        data.setUnprocessedEventsCount(pendingEvents.size());
        data.setUnprocessedEvents(pendingEvents);

        // Observe system state
        data.setSystemState(stateModel.getStateSnapshot(userId_long));

        observabilityService.logObservationPhase(userId_long, convertToMap(data));

        return data;
    }

    /**
     * PHASE 2: ANALYSIS - Analyze observations
     */
    private AnalysisData analyzeObservations(String userId, ObservationData observations) {
        log.debug("ANALYZE: Processing observations");
        long userId_long = Long.parseLong(userId);

        AnalysisData data = new AnalysisData();
        data.setAnalyzedAt(LocalDateTime.now());

        // Analyze goal distribution
        data.setHighPriorityGoalCount((int) observations.getActiveGoals().stream()
                .filter(g -> g.getPriority() == Goal.GoalPriority.HIGH || g.getPriority() == Goal.GoalPriority.CRITICAL)
                .count());

        // Identify critical events
        data.setCriticalEventsCount((int) observations.getUnprocessedEvents().stream()
                .filter(e -> e.getImpactLevel() == CognitiveEvent.ImpactLevel.CRITICAL)
                .count());

        // Check system health
        boolean systemHealthy = data.getHighPriorityGoalCount() < 5
                && data.getCriticalEventsCount() < 3
                && observations.getUnprocessedEventsCount() < 50;

        data.setSystemHealthy(systemHealthy);

        // Identify bottlenecks
        data.setIdentifiedBottlenecks(identifyBottlenecks(observations));

        observabilityService.logAnalysisPhase(userId_long, convertToMap(data));

        return data;
    }

    /**
     * Identify system bottlenecks
     */
    private List<String> identifyBottlenecks(ObservationData observations) {
        List<String> bottlenecks = new ArrayList<>();

        if (observations.getUnprocessedEventsCount() > 20) {
            bottlenecks.add("Event queue backlog");
        }

        if (observations.getActiveGoalsCount() > 10) {
            bottlenecks.add("Too many concurrent goals");
        }

        Double load = (Double) observations.getSystemState().get("cognitiveLoad");
        if (load != null && load > 0.7) {
            bottlenecks.add("High cognitive load");
        }

        return bottlenecks;
    }

    /**
     * PHASE 3: PLANNING - Create execution plans
     */
    private PlanningData createExecutionPlans(String userId, AnalysisData analysis) {
        log.debug("PLAN: Creating execution plans");
        long userId_long = Long.parseLong(userId);

        PlanningData data = new PlanningData();
        data.setPlanningStartedAt(LocalDateTime.now());

        // Create plans for high-priority goals
        List<Goal> goalsToDecompose = goalService.getHighPriorityGoals(userId_long);

        for (Goal goal : goalsToDecompose) {
            try {
                var plan = planningEngine.decomposeGoal(userId, goal.getId());
                if (plan.getStatus().equals("GENERATED")) {
                    data.getPlans().add(plan);
                }
            } catch (Exception e) {
                log.warn("Failed to decompose goal {}: {}", goal.getId(), e.getMessage());
            }
        }

        data.setPlansGenerated(data.getPlans().size());

        observabilityService.logPlanningPhase(userId_long, convertToMap(data));

        return data;
    }

    /**
     * PHASE 4: EXECUTION - Execute autonomous actions
     */
    private ExecutionData executeAutonomousActions(String userId, PlanningData planning) {
        log.debug("EXECUTE: Executing autonomous actions");
        long userId_long = Long.parseLong(userId);

        ExecutionData data = new ExecutionData();
        data.setExecutionStartedAt(LocalDateTime.now());

        // Check if system can execute autonomously
        if (!stateModel.canExecuteAutonomously(userId_long)) {
            data.setExecuted(false);
            data.setReason("System not in autonomous execution state");
            return data;
        }

        // Identify execution candidates
        List<AutonomousExecutionEngine.AutonomousExecutionCandidate> candidates =
                executionEngine.identifyExecutionCandidates(userId);

        data.setCandidatesFound(candidates.size());

        // Execute safe candidates (no approval needed)
        for (AutonomousExecutionEngine.AutonomousExecutionCandidate candidate : candidates) {
            if (!candidate.getApprovalRequired() && candidate.getConfidenceScore() > 0.7) {
                try {
                    var result = executionEngine.executeGoalAutonomously(userId, candidate.getGoalId(), true);

                    if (result.getStatus() == AutonomousExecutionEngine.ExecutionStatus.SUCCESS) {
                        data.setSuccessfulExecutions(data.getSuccessfulExecutions() + 1);
                        data.addExecutedGoal(candidate.getGoalId());
                    }
                } catch (Exception e) {
                    log.error("Error executing goal {}: {}", candidate.getGoalId(), e.getMessage());
                    data.setFailedExecutions(data.getFailedExecutions() + 1);
                }
            }
        }

        data.setExecuted(data.getSuccessfulExecutions() > 0);

        observabilityService.logExecutionPhase(userId_long, convertToMap(data));

        return data;
    }

    /**
     * PHASE 5: REFLECTION - Reflect on execution
     */
    private ReflectionData performReflection(String userId, ExecutionData execution) {
        log.debug("REFLECT: Performing reflection");
        long userId_long = Long.parseLong(userId);

        ReflectionData data = new ReflectionData();
        data.setReflectionStartedAt(LocalDateTime.now());

        // Enter reflection mode
        stateModel.enterReflectionMode(userId_long);

        try {
            // Reflect on successful executions
            for (Long executedGoalId : execution.getExecutedGoals()) {
                try {
                    var reflection = reflectionEngine.reflectOnGoal(userId, executedGoalId);
                    if (reflection.getInsights() != null) {
                        data.getReflections().add(reflection);
                    }
                } catch (Exception e) {
                    log.warn("Error reflecting on goal {}: {}", executedGoalId, e.getMessage());
                }
            }

            // Analyze patterns
            var patterns = reflectionEngine.analyzeCognitivePatterns(userId);
            data.setCognitivePatterns(patterns);

            observabilityService.logReflectionPhase(userId_long, convertToMap(data));

        } finally {
            // Exit reflection mode
            stateModel.exitReflectionMode(userId_long);
        }

        return data;
    }

    /**
     * PHASE 6: LEARNING - Store insights for future improvement
     */
    private void learningPhase(String userId, ReflectionData reflection) {
        log.debug("LEARN: Storing learning insights");

        // Store successful patterns in memory
        for (var ref : reflection.getReflections()) {
            String key = "Learned pattern: " + ref.getObjective();
            memoryService.storeLongTerm(userId, key, ref.getInsights());
        }

        // Update confidence scores based on success
        if (!reflection.getReflections().isEmpty()) {
            stateModel.updateReasoningConfidence(Long.parseLong(userId), 0.7);
        }
    }

    /**
     * Convert object to map for logging
     */
    private Map<String, Object> convertToMap(Object obj) {
        return Map.of("class", obj.getClass().getSimpleName(), "data", obj.toString());
    }

    /**
     * Cognitive Cycle Result
     */
    public static class CognitiveCycleResult {
        public String userId;
        public String status;
        public LocalDateTime startTime;
        public LocalDateTime endTime;
        public ObservationData observations;
        public AnalysisData analysis;
        public PlanningData planning;
        public ExecutionData execution;
        public ReflectionData reflection;
        public Boolean learningOccurred;
        public String error;

        // Getters and setters
        public String getUserId() { return userId; }
        public void setUserId(String userId) { this.userId = userId; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public LocalDateTime getStartTime() { return startTime; }
        public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
        public LocalDateTime getEndTime() { return endTime; }
        public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
        public ObservationData getObservations() { return observations; }
        public void setObservations(ObservationData observations) { this.observations = observations; }
        public AnalysisData getAnalysis() { return analysis; }
        public void setAnalysis(AnalysisData analysis) { this.analysis = analysis; }
        public PlanningData getPlanning() { return planning; }
        public void setPlanning(PlanningData planning) { this.planning = planning; }
        public ExecutionData getExecution() { return execution; }
        public void setExecution(ExecutionData execution) { this.execution = execution; }
        public ReflectionData getReflection() { return reflection; }
        public void setReflection(ReflectionData reflection) { this.reflection = reflection; }
        public Boolean getLearningOccurred() { return learningOccurred; }
        public void setLearningOccurred(Boolean learningOccurred) { this.learningOccurred = learningOccurred; }
        public String getError() { return error; }
        public void setError(String error) { this.error = error; }
    }

    public static class ObservationData {
        public LocalDateTime observedAt;
        public Integer activeGoalsCount;
        public List<Goal> activeGoals;
        public Integer unprocessedEventsCount;
        public List<CognitiveEvent> unprocessedEvents;
        public Map<String, Object> systemState;

        public LocalDateTime getObservedAt() { return observedAt; }
        public void setObservedAt(LocalDateTime observedAt) { this.observedAt = observedAt; }
        public Integer getActiveGoalsCount() { return activeGoalsCount; }
        public void setActiveGoalsCount(Integer activeGoalsCount) { this.activeGoalsCount = activeGoalsCount; }
        public List<Goal> getActiveGoals() { return activeGoals; }
        public void setActiveGoals(List<Goal> activeGoals) { this.activeGoals = activeGoals; }
        public Integer getUnprocessedEventsCount() { return unprocessedEventsCount; }
        public void setUnprocessedEventsCount(Integer unprocessedEventsCount) { this.unprocessedEventsCount = unprocessedEventsCount; }
        public List<CognitiveEvent> getUnprocessedEvents() { return unprocessedEvents; }
        public void setUnprocessedEvents(List<CognitiveEvent> unprocessedEvents) { this.unprocessedEvents = unprocessedEvents; }
        public Map<String, Object> getSystemState() { return systemState; }
        public void setSystemState(Map<String, Object> systemState) { this.systemState = systemState; }
    }

    public static class AnalysisData {
        public LocalDateTime analyzedAt;
        public Integer highPriorityGoalCount;
        public Integer criticalEventsCount;
        public Boolean systemHealthy;
        public List<String> identifiedBottlenecks;

        public LocalDateTime getAnalyzedAt() { return analyzedAt; }
        public void setAnalyzedAt(LocalDateTime analyzedAt) { this.analyzedAt = analyzedAt; }
        public Integer getHighPriorityGoalCount() { return highPriorityGoalCount; }
        public void setHighPriorityGoalCount(Integer highPriorityGoalCount) { this.highPriorityGoalCount = highPriorityGoalCount; }
        public Integer getCriticalEventsCount() { return criticalEventsCount; }
        public void setCriticalEventsCount(Integer criticalEventsCount) { this.criticalEventsCount = criticalEventsCount; }
        public Boolean getSystemHealthy() { return systemHealthy; }
        public void setSystemHealthy(Boolean systemHealthy) { this.systemHealthy = systemHealthy; }
        public List<String> getIdentifiedBottlenecks() { return identifiedBottlenecks; }
        public void setIdentifiedBottlenecks(List<String> identifiedBottlenecks) { this.identifiedBottlenecks = identifiedBottlenecks; }
    }

    public static class PlanningData {
        public LocalDateTime planningStartedAt;
        public List<PlanningEngine.DecompositionPlan> plans = new ArrayList<>();
        public Integer plansGenerated;

        public LocalDateTime getPlanningStartedAt() { return planningStartedAt; }
        public void setPlanningStartedAt(LocalDateTime planningStartedAt) { this.planningStartedAt = planningStartedAt; }
        public List<PlanningEngine.DecompositionPlan> getPlans() { return plans; }
        public void setPlans(List<PlanningEngine.DecompositionPlan> plans) { this.plans = plans; }
        public Integer getPlansGenerated() { return plansGenerated; }
        public void setPlansGenerated(Integer plansGenerated) { this.plansGenerated = plansGenerated; }
    }

    public static class ExecutionData {
        public LocalDateTime executionStartedAt;
        public Boolean executed;
        public String reason;
        public Integer candidatesFound;
        public Integer successfulExecutions = 0;
        public Integer failedExecutions = 0;
        public List<Long> executedGoals = new ArrayList<>();

        public LocalDateTime getExecutionStartedAt() { return executionStartedAt; }
        public void setExecutionStartedAt(LocalDateTime executionStartedAt) { this.executionStartedAt = executionStartedAt; }
        public Boolean getExecuted() { return executed; }
        public void setExecuted(Boolean executed) { this.executed = executed; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        public Integer getCandidatesFound() { return candidatesFound; }
        public void setCandidatesFound(Integer candidatesFound) { this.candidatesFound = candidatesFound; }
        public Integer getSuccessfulExecutions() { return successfulExecutions; }
        public void setSuccessfulExecutions(Integer successfulExecutions) { this.successfulExecutions = successfulExecutions; }
        public Integer getFailedExecutions() { return failedExecutions; }
        public void setFailedExecutions(Integer failedExecutions) { this.failedExecutions = failedExecutions; }
        public List<Long> getExecutedGoals() { return executedGoals; }
        public void setExecutedGoals(List<Long> executedGoals) { this.executedGoals = executedGoals; }
        public void addExecutedGoal(Long goalId) { this.executedGoals.add(goalId); }
    }

    public static class ReflectionData {
        public LocalDateTime reflectionStartedAt;
        public List<ReflectiveReasoningEngine.ReflectionResult> reflections = new ArrayList<>();
        public ReflectiveReasoningEngine.CognitivePatternAnalysis cognitivePatterns;

        public LocalDateTime getReflectionStartedAt() { return reflectionStartedAt; }
        public void setReflectionStartedAt(LocalDateTime reflectionStartedAt) { this.reflectionStartedAt = reflectionStartedAt; }
        public List<ReflectiveReasoningEngine.ReflectionResult> getReflections() { return reflections; }
        public void setReflections(List<ReflectiveReasoningEngine.ReflectionResult> reflections) { this.reflections = reflections; }
        public ReflectiveReasoningEngine.CognitivePatternAnalysis getCognitivePatterns() { return cognitivePatterns; }
        public void setCognitivePatterns(ReflectiveReasoningEngine.CognitivePatternAnalysis cognitivePatterns) { this.cognitivePatterns = cognitivePatterns; }
    }
}

