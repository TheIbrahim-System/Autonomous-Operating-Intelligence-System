package Future.Jarvis.metacognition;

import Future.Jarvis.metacognition.model.*;
import Future.Jarvis.repositories.CognitiveStateRepository;
import Future.Jarvis.repositories.GoalRepository;
import Future.Jarvis.world.WorldModelEngine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
@RequiredArgsConstructor
public class MetaCognitionEngine {

    private final WorldModelEngine worldModelEngine;
    private final CognitiveHealthMonitoringService healthMonitoringService;
    private final PredictionValidationEngine predictionValidationEngine;
    private final CognitiveQualityScoringService scoringService;
    private final DynamicReasoningStrategyService reasoningStrategyService;
    private final AdaptiveAgentOrchestrationService orchestrationService;
    private final SelfOptimizationEngine selfOptimizationEngine;
    private final FailureAnalysisRecoveryEngine failureRecoveryEngine;
    private final ExplainabilityIntrospectionService explainabilityService;
    private final MetaMemoryService metaMemoryService;
    private final MetaCognitiveObservabilityService observabilityService;

    private final GoalRepository goalRepository;
    private final CognitiveStateRepository cognitiveStateRepository;

    @Value("${jarvis.meta.enabled:true}")
    private boolean metaEnabled;

    private final Map<Long, Deque<MetaCognitiveSnapshot>> history = new ConcurrentHashMap<>();
    private final Map<Long, AtomicInteger> activeDepth = new ConcurrentHashMap<>();
    private static final int MAX_HISTORY = 120;
    private static final int MAX_DEPTH = 1;

    @Scheduled(fixedDelayString = "${jarvis.meta.introspection.interval-ms:60000}", initialDelay = 30000)
    public void scheduledIntrospection() {
        if (!metaEnabled) {
            return;
        }
        for (Long userId : collectKnownUsers()) {
            try {
                runIntrospectionCycle(userId, "scheduled");
            } catch (Exception ex) {
                log.error("Meta introspection failed for user {}: {}", userId, ex.getMessage(), ex);
            }
        }
    }

    public MetaCognitiveSnapshot runIntrospectionCycle(Long userId, String trigger) {
        if (!metaEnabled) {
            return fallbackSnapshot(userId, trigger, "Meta-cognition disabled by configuration");
        }

        AtomicInteger depth = activeDepth.computeIfAbsent(userId, ignored -> new AtomicInteger(0));
        if (depth.incrementAndGet() > MAX_DEPTH) {
            depth.decrementAndGet();
            return fallbackSnapshot(userId, trigger, "Skipped due to recursion guard");
        }

        try {
            var worldSnapshot = worldModelEngine.refreshWorldState(userId, "meta_" + trigger, Map.of());
            var worldValidation = worldModelEngine.validate(userId);
            var health = healthMonitoringService.monitor(userId);
            observabilityService.logHealthStatus(userId, health);

            var predictionValidation = predictionValidationEngine.validate(userId, worldSnapshot);
            var scorecard = scoringService.score(userId, health, predictionValidation);
            var reasoningMode = reasoningStrategyService.choose(scorecard, health);
            var orchestration = orchestrationService.recommend(scorecard, health, reasoningMode);
            var optimization = selfOptimizationEngine.optimize(userId, scorecard, health, reasoningMode);
            var recovery = failureRecoveryEngine.analyze(scorecard, health, predictionValidation, worldValidation);
            var explanations = explainabilityService.explain(
                    scorecard, health, reasoningMode, optimization, recovery, predictionValidation
            );

            MetaCognitiveSnapshot snapshot = new MetaCognitiveSnapshot(
                    userId,
                    trigger,
                    scorecard,
                    health,
                    predictionValidation,
                    reasoningMode,
                    orchestration,
                    optimization,
                    recovery,
                    explanations,
                    LocalDateTime.now()
            );

            appendHistory(userId, snapshot);
            observabilityService.logIntrospectionCycle(userId, snapshot);
            observabilityService.logOptimizationEvent(userId, optimization);
            if (recovery.recoveryRequired()) {
                observabilityService.logFailureRecovery(userId, recovery);
            }

            metaMemoryService.record(userId, "introspection_cycle",
                    "Meta-cognitive cycle executed with mode=" + reasoningMode,
                    Map.of(
                            "overallConfidence", scorecard.overallConfidence(),
                            "uncertainty", scorecard.uncertaintyEstimate(),
                            "optimizationApplied", optimization.optimized(),
                            "recoveryRequired", recovery.recoveryRequired()
                    ),
                    scorecard.overallConfidence());

            return snapshot;
        } finally {
            depth.decrementAndGet();
        }
    }

    public MetaCognitiveSnapshot latest(Long userId) {
        Deque<MetaCognitiveSnapshot> snapshots = history.get(userId);
        if (snapshots == null || snapshots.isEmpty()) {
            return runIntrospectionCycle(userId, "on_demand");
        }
        synchronized (snapshots) {
            return snapshots.peekLast();
        }
    }

    public List<MetaCognitiveSnapshot> history(Long userId, int limit) {
        Deque<MetaCognitiveSnapshot> snapshots = history.get(userId);
        if (snapshots == null) {
            return List.of();
        }
        synchronized (snapshots) {
            List<MetaCognitiveSnapshot> copy = new ArrayList<>(snapshots);
            Collections.reverse(copy);
            return copy.stream().limit(Math.max(1, limit)).toList();
        }
    }

    public Map<String, Object> diagnostics(Long userId) {
        MetaCognitiveSnapshot latest = latest(userId);
        return Map.of(
                "historySize", history(userId, 1000).size(),
                "mode", latest.reasoningMode(),
                "overallConfidence", latest.qualityScorecard().overallConfidence(),
                "uncertainty", latest.qualityScorecard().uncertaintyEstimate(),
                "runawayRisk", latest.healthStatus().runawayRisk(),
                "reflectionLoopRisk", latest.healthStatus().reflectionLoopRisk(),
                "optimizationProfile", selfOptimizationEngine.profile(userId),
                "metaMemory", metaMemoryService.summarize(userId)
        );
    }

    public boolean rollbackOptimization(Long userId, String reason) {
        return selfOptimizationEngine.rollbackLast(userId, reason);
    }

    private void appendHistory(Long userId, MetaCognitiveSnapshot snapshot) {
        Deque<MetaCognitiveSnapshot> snapshots = history.computeIfAbsent(userId, ignored -> new ArrayDeque<>());
        synchronized (snapshots) {
            snapshots.addLast(snapshot);
            while (snapshots.size() > MAX_HISTORY) {
                snapshots.removeFirst();
            }
        }
    }

    private Set<Long> collectKnownUsers() {
        Set<Long> userIds = new HashSet<>();
        goalRepository.findAll().forEach(goal -> userIds.add(goal.getUserId()));
        cognitiveStateRepository.findAll().forEach(state -> userIds.add(state.getUserId()));
        return userIds;
    }

    private MetaCognitiveSnapshot fallbackSnapshot(Long userId, String trigger, String reason) {
        CognitiveHealthStatus health = new CognitiveHealthStatus(
                0.5, 0.5, 0.5, 0.5, 0.5, 0.5, 1,
                false, true, Map.of("reason", reason), LocalDateTime.now());
        CognitiveQualityScorecard scorecard = new CognitiveQualityScorecard(
                0.5, 0.5, 0.5, 0.5, 0.5, 0.5, 0.5, 0.5, 0.5, "STABLE", LocalDateTime.now());
        PredictionValidationResult pred = new PredictionValidationResult(0.5, 0.5, 0, "INSUFFICIENT_DATA", LocalDateTime.now());
        return new MetaCognitiveSnapshot(
                userId, trigger, scorecard, health, pred,
                ReasoningMode.SAFETY_ESCALATED,
                new OrchestrationRecommendation(1, "SEQUENTIAL_SAFE", List.of("PLANNER"), reason, LocalDateTime.now()),
                new OptimizationResult(false, List.of(), reason, LocalDateTime.now()),
                new FailureRecoveryPlan(true, "RECURSION_GUARD", List.of(
                        new RecoveryAction("PAUSE_REFLECTION", "HIGH", reason, false)), reason, LocalDateTime.now()),
                Map.of("guard", reason),
                LocalDateTime.now()
        );
    }
}
