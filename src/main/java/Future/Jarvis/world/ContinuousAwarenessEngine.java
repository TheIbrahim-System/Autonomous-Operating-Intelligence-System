package Future.Jarvis.world;

import Future.Jarvis.entities.CognitiveState;
import Future.Jarvis.entities.Goal;
import Future.Jarvis.repositories.CognitiveEventRepository;
import Future.Jarvis.repositories.CognitiveStateRepository;
import Future.Jarvis.repositories.GoalRepository;
import Future.Jarvis.world.model.AwarenessAlert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class ContinuousAwarenessEngine {

    private final GoalRepository goalRepository;
    private final CognitiveStateRepository cognitiveStateRepository;
    private final CognitiveEventRepository cognitiveEventRepository;
    private final WorldModelEngine worldModelEngine;
    private final WorldModelObservabilityService observabilityService;

    private final Map<Long, LocalDateTime> cooldownByUser = new ConcurrentHashMap<>();

    @Value("${jarvis.world.awareness.enabled:true}")
    private boolean awarenessEnabled;

    @Scheduled(fixedDelayString = "${jarvis.world.awareness.interval-ms:45000}", initialDelay = 20000)
    public void monitorContinuously() {
        if (!awarenessEnabled) {
            return;
        }

        for (Long userId : collectKnownUsers()) {
            List<AwarenessAlert> alerts = evaluateAwareness(userId);
            observabilityService.logAwarenessAlerts(userId, alerts);
            if (!alerts.isEmpty() && canTriggerRefresh(userId)) {
                worldModelEngine.refreshWorldState(userId, "awareness_alert", Map.of("alerts", alerts.size()));
                cooldownByUser.put(userId, LocalDateTime.now());
            }
        }
    }

    public List<AwarenessAlert> evaluateAwareness(Long userId) {
        List<AwarenessAlert> alerts = new ArrayList<>();

        List<Goal> activeGoals = goalRepository.findByUserIdAndStatus(userId, Goal.GoalStatus.ACTIVE);
        long unprocessedEvents = cognitiveEventRepository.countByUserIdAndProcessedFalse(userId);
        CognitiveState state = cognitiveStateRepository.findByUserId(userId).orElse(null);

        if (unprocessedEvents > 15) {
            alerts.add(alert(userId, "EVENT_BACKLOG", "HIGH",
                    "Unprocessed event queue is above safe threshold",
                    Map.of("unprocessedEvents", unprocessedEvents)));
        }

        int stalledGoals = (int) activeGoals.stream()
                .filter(goal -> goal.getLastExecutedAt() == null
                        || goal.getLastExecutedAt().isBefore(LocalDateTime.now().minusHours(12)))
                .count();
        if (stalledGoals > 0) {
            alerts.add(alert(userId, "STALLED_GOALS", "MEDIUM",
                    "One or more active goals are stalled",
                    Map.of("stalledGoals", stalledGoals, "activeGoals", activeGoals.size())));
        }

        if (state != null && Boolean.TRUE.equals(state.getReflectionModeActive()) && unprocessedEvents > 8) {
            alerts.add(alert(userId, "MODE_CONFLICT", "MEDIUM",
                    "Reflection mode active while event pressure is high",
                    Map.of("reflectionMode", true, "unprocessedEvents", unprocessedEvents)));
        }

        if (activeGoals.size() > 8) {
            alerts.add(alert(userId, "GOAL_CONTENTION", "LOW",
                    "High concurrent goal count may reduce execution focus",
                    Map.of("activeGoals", activeGoals.size())));
        }

        return alerts;
    }

    private AwarenessAlert alert(Long userId, String type, String severity,
                                 String message, Map<String, Object> details) {
        return new AwarenessAlert(
                "alert-" + userId + "-" + type + "-" + System.nanoTime(),
                type,
                severity,
                message,
                LocalDateTime.now(),
                details
        );
    }

    private Set<Long> collectKnownUsers() {
        Set<Long> userIds = new HashSet<>();
        goalRepository.findAll().forEach(goal -> userIds.add(goal.getUserId()));
        cognitiveStateRepository.findAll().forEach(state -> userIds.add(state.getUserId()));
        return userIds;
    }

    private boolean canTriggerRefresh(Long userId) {
        LocalDateTime last = cooldownByUser.get(userId);
        return last == null || last.isBefore(LocalDateTime.now().minusMinutes(5));
    }
}
