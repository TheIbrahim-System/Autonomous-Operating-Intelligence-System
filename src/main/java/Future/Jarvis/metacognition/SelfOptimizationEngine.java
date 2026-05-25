package Future.Jarvis.metacognition;

import Future.Jarvis.metacognition.model.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class SelfOptimizationEngine {

    private final SelfOptimizationGovernanceService governanceService;
    private final MetaMemoryService metaMemoryService;

    @Value("${jarvis.meta.optimization.min-interval-ms:300000}")
    private long minOptimizationIntervalMs;

    private final Map<Long, OptimizationProfile> profiles = new ConcurrentHashMap<>();
    private final Map<Long, Deque<OptimizationProfile>> rollbackStack = new ConcurrentHashMap<>();
    private final Map<Long, Long> lastOptimizationTime = new ConcurrentHashMap<>();

    public OptimizationResult optimize(Long userId,
                                       CognitiveQualityScorecard scorecard,
                                       CognitiveHealthStatus healthStatus,
                                       ReasoningMode mode) {
        if (!canOptimizeNow(userId)) {
            return new OptimizationResult(false, List.of(), "Optimization skipped due to cooldown", LocalDateTime.now());
        }

        OptimizationProfile profile = profiles.computeIfAbsent(userId, ignored -> new OptimizationProfile());
        OptimizationProfile previous = profile.copy();
        List<OptimizationAction> actions = new ArrayList<>();

        if (scorecard.memoryRetrievalQuality() < 0.55) {
            int before = profile.getMemoryRetrievalLimit();
            profile.setMemoryRetrievalLimit(Math.min(50, before + 5));
            actions.add(action("MEMORY_TUNING", "memory_retrieval_limit",
                    String.valueOf(before), String.valueOf(profile.getMemoryRetrievalLimit()),
                    "Low memory retrieval quality"));
        }

        if (scorecard.planningEfficiency() < 0.5 || healthStatus.planningRecursionDepth() > 6) {
            int before = profile.getPlanningDepthLimit();
            profile.setPlanningDepthLimit(Math.max(2, before - 1));
            actions.add(action("PLANNING_TUNING", "planning_depth_limit",
                    String.valueOf(before), String.valueOf(profile.getPlanningDepthLimit()),
                    "Planning recursion depth and efficiency indicate overhead"));
        }

        if (mode == ReasoningMode.DEEP_REFLECTIVE && scorecard.uncertaintyEstimate() > 0.6) {
            double before = profile.getPromptTemperatureBias();
            profile.setPromptTemperatureBias(Math.max(-0.3, before - 0.05));
            actions.add(action("REASONING_TUNING", "prompt_temperature_bias",
                    String.format("%.2f", before), String.format("%.2f", profile.getPromptTemperatureBias()),
                    "High uncertainty requires more deterministic responses"));
        }

        if (healthStatus.eventQueuePressure() > 0.7) {
            double before = profile.getEventPriorityBias();
            profile.setEventPriorityBias(Math.min(0.25, before + 0.05));
            actions.add(action("PRIORITIZATION_TUNING", "event_priority_bias",
                    String.format("%.2f", before), String.format("%.2f", profile.getEventPriorityBias()),
                    "High queue pressure requires stronger event prioritization"));
        }

        if (actions.isEmpty()) {
            return new OptimizationResult(false, List.of(), "No optimization actions required", LocalDateTime.now());
        }

        boolean approved = actions.stream().allMatch(governanceService::isAllowed) && governanceService.withinBounds(profile);
        if (!approved) {
            profiles.put(userId, previous);
            return new OptimizationResult(false, List.of(), "Governance rejected optimization", LocalDateTime.now());
        }

        Deque<OptimizationProfile> stack = rollbackStack.computeIfAbsent(userId, ignored -> new ArrayDeque<>());
        synchronized (stack) {
            stack.addLast(previous);
            while (stack.size() > 20) {
                stack.removeFirst();
            }
        }

        actions = actions.stream()
                .map(action -> new OptimizationAction(
                        action.actionId(), action.actionType(), action.target(),
                        action.previousValue(), action.newValue(), action.rationale(),
                        action.reversible(), action.bounded(), "APPLIED", action.createdAt()))
                .toList();

        lastOptimizationTime.put(userId, System.currentTimeMillis());
        metaMemoryService.record(userId,
                "optimization",
                "Applied " + actions.size() + " bounded optimization actions",
                Map.of("actions", actions.size(), "mode", mode.name()),
                scorecard.overallConfidence());

        return new OptimizationResult(true, actions, "Optimization applied successfully", LocalDateTime.now());
    }

    public boolean rollbackLast(Long userId, String reason) {
        Deque<OptimizationProfile> stack = rollbackStack.get(userId);
        if (stack == null) {
            return false;
        }
        OptimizationProfile previous;
        synchronized (stack) {
            previous = stack.pollLast();
        }
        if (previous == null) {
            return false;
        }
        profiles.put(userId, previous);
        metaMemoryService.record(userId, "optimization_rollback",
                "Rollback executed: " + reason,
                Map.of("reason", reason),
                0.85);
        return true;
    }

    public OptimizationProfile profile(Long userId) {
        return profiles.computeIfAbsent(userId, ignored -> new OptimizationProfile()).copy();
    }

    private boolean canOptimizeNow(Long userId) {
        Long previous = lastOptimizationTime.get(userId);
        return previous == null || (System.currentTimeMillis() - previous) >= minOptimizationIntervalMs;
    }

    private OptimizationAction action(String actionType, String target, String previousValue,
                                      String newValue, String rationale) {
        return new OptimizationAction(
                "opt-" + UUID.randomUUID(),
                actionType,
                target,
                previousValue,
                newValue,
                rationale,
                true,
                true,
                "PROPOSED",
                LocalDateTime.now()
        );
    }
}
