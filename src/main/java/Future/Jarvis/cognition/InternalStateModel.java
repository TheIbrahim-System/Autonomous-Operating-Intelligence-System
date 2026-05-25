package Future.Jarvis.cognition;

import Future.Jarvis.entities.CognitiveState;
import Future.Jarvis.repositories.CognitiveStateRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Internal System State Model for Stage 4: Cognitive Awareness Layer
 * Tracks the system's cognitive state, awareness, and operational metrics.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InternalStateModel {

    private final CognitiveStateRepository stateRepository;
    private final GoalManagementService goalManagementService;
    private final CognitiveEventBus eventBus;
    private final CognitiveObservabilityService observabilityService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final double MAX_COGNITIVE_LOAD = 1.0;
    private static final double CRITICAL_LOAD_THRESHOLD = 0.8;

    /**
     * Initialize cognitive state for a new user
     */
    public CognitiveState initializeState(Long userId) {
        log.info("Initializing cognitive state for user {}", userId);

        CognitiveState state = CognitiveState.builder()
                .userId(userId)
                .cognitiveLoad(0.0)
                .activeGoalsCount(0)
                .pendingPlansCount(0)
                .unprocessedEventsCount(0)
                .memoryConfidenceScore(0.5)
                .reasoningConfidenceScore(0.5)
                .failureCount(0)
                .energyLevel(50)
                .reflectionModeActive(false)
                .updatedAt(LocalDateTime.now())
                .build();

        return stateRepository.save(state);
    }

    /**
     * Get or create cognitive state for user
     */
    public CognitiveState getOrCreateState(Long userId) {
        Optional<CognitiveState> existing = stateRepository.findByUserId(userId);
        if (existing.isPresent()) {
            return existing.get();
        }
        return initializeState(userId);
    }

    /**
     * Update cognitive load
     */
    public void updateCognitiveLoad(Long userId) {
        CognitiveState state = getOrCreateState(userId);

        // Calculate load based on pending work
        int activeGoals = goalManagementService.getActiveGoals(userId).size();
        long unprocessedEvents = eventBus.countUnprocessedEvents(userId);

        // Formula: (activeGoals * 0.3 + unprocessedEvents * 0.5) / max
        double load = Math.min(MAX_COGNITIVE_LOAD,
                (activeGoals * 0.3 + unprocessedEvents * 0.5) / 10.0);

        state.setCognitiveLoad(load);
        state.setActiveGoalsCount(activeGoals);
        state.setUnprocessedEventsCount(Math.toIntExact(unprocessedEvents));
        state.setUpdatedAt(LocalDateTime.now());

        if (load > CRITICAL_LOAD_THRESHOLD) {
            state.setEnergyLevel(Math.max(10, state.getEnergyLevel() - 5));
            log.warn("High cognitive load for user {}: {}", userId, load);
        } else if (load < 0.3) {
            state.setEnergyLevel(Math.min(100, state.getEnergyLevel() + 2));
        }

        CognitiveState updated = stateRepository.save(state);
        observabilityService.logCognitiveLoad(userId, load, "Calculated from active goals and events");
    }

    /**
     * Update memory confidence score
     */
    public void updateMemoryConfidence(Long userId, Double newConfidence) {
        CognitiveState state = getOrCreateState(userId);

        double oldConfidence = state.getMemoryConfidenceScore();
        state.setMemoryConfidenceScore(newConfidence);
        state.setUpdatedAt(LocalDateTime.now());

        stateRepository.save(state);
        observabilityService.logStateUpdate(userId, "MEMORY_CONFIDENCE", oldConfidence, newConfidence);
    }

    /**
     * Update reasoning confidence score
     */
    public void updateReasoningConfidence(Long userId, Double newConfidence) {
        CognitiveState state = getOrCreateState(userId);

        double oldConfidence = state.getReasoningConfidenceScore();
        state.setReasoningConfidenceScore(newConfidence);
        state.setUpdatedAt(LocalDateTime.now());

        stateRepository.save(state);
        observabilityService.logStateUpdate(userId, "REASONING_CONFIDENCE", oldConfidence, newConfidence);
    }

    /**
     * Set focus goal
     */
    public void setFocusGoal(Long userId, Long goalId) {
        CognitiveState state = getOrCreateState(userId);

        Long oldFocusGoal = state.getFocusGoalId();
        state.setFocusGoalId(goalId);
        state.setUpdatedAt(LocalDateTime.now());

        stateRepository.save(state);
        observabilityService.logStateUpdate(userId, "FOCUS_GOAL", oldFocusGoal, goalId);
    }

    /**
     * Mark cognitive cycle completion
     */
    public void recordCognitiveCycleCompletion(Long userId, boolean successful) {
        CognitiveState state = getOrCreateState(userId);

        state.setLastCognitiveCycleAt(LocalDateTime.now());

        if (successful) {
            state.setFailureCount(0);
            state.setEnergyLevel(Math.min(100, state.getEnergyLevel() + 5));
            log.debug("Successful cognitive cycle for user {}", userId);
        } else {
            state.setLastFailureAt(LocalDateTime.now());
            state.setFailureCount((state.getFailureCount() != null ? state.getFailureCount() : 0) + 1);

            // Reduce energy on consecutive failures
            if (state.getFailureCount() > 3) {
                state.setEnergyLevel(Math.max(10, state.getEnergyLevel() - 10));
            }
        }

        state.setUpdatedAt(LocalDateTime.now());
        stateRepository.save(state);
    }

    /**
     * Enter reflection mode
     */
    public void enterReflectionMode(Long userId) {
        CognitiveState state = getOrCreateState(userId);

        state.setReflectionModeActive(true);
        state.setLastReflectionAt(LocalDateTime.now());
        state.setUpdatedAt(LocalDateTime.now());

        stateRepository.save(state);
        log.info("Entered reflection mode for user {}", userId);
    }

    /**
     * Exit reflection mode
     */
    public void exitReflectionMode(Long userId) {
        CognitiveState state = getOrCreateState(userId);

        state.setReflectionModeActive(false);
        state.setUpdatedAt(LocalDateTime.now());

        stateRepository.save(state);
        log.info("Exited reflection mode for user {}", userId);
    }

    /**
     * Check if system is in critical state
     */
    public boolean isCriticalState(Long userId) {
        CognitiveState state = getOrCreateState(userId);

        // Critical if: high load AND low energy AND high failures
        return state.getCognitiveLoad() > CRITICAL_LOAD_THRESHOLD
                && state.getEnergyLevel() < 20
                && state.getFailureCount() > 5;
    }

    /**
     * Check if system can handle autonomous execution
     */
    public boolean canExecuteAutonomously(Long userId) {
        CognitiveState state = getOrCreateState(userId);

        // Can execute if: reasonable load AND good energy AND low recent failures
        return state.getCognitiveLoad() < 0.7
                && state.getEnergyLevel() > 40
                && (state.getFailureCount() == null || state.getFailureCount() < 3)
                && state.getReasoningConfidenceScore() > 0.6;
    }

    /**
     * Get comprehensive state snapshot
     */
    public Map<String, Object> getStateSnapshot(Long userId) {
        CognitiveState state = getOrCreateState(userId);

        Map<String, Object> snapshot = new HashMap<>();
        snapshot.put("userId", userId);
        snapshot.put("cognitiveLoad", state.getCognitiveLoad());
        snapshot.put("isCritical", state.getCognitiveLoad() > CRITICAL_LOAD_THRESHOLD);
        snapshot.put("activeGoalsCount", state.getActiveGoalsCount());
        snapshot.put("pendingPlansCount", state.getPendingPlansCount());
        snapshot.put("unprocessedEventsCount", state.getUnprocessedEventsCount());
        snapshot.put("memoryConfidenceScore", state.getMemoryConfidenceScore());
        snapshot.put("reasoningConfidenceScore", state.getReasoningConfidenceScore());
        snapshot.put("focusGoalId", state.getFocusGoalId());
        snapshot.put("lastCognitiveCycleAt", state.getLastCognitiveCycleAt());
        snapshot.put("failureCount", state.getFailureCount());
        snapshot.put("energyLevel", state.getEnergyLevel());
        snapshot.put("reflectionModeActive", state.getReflectionModeActive());
        snapshot.put("canExecuteAutonomously", canExecuteAutonomously(userId));
        snapshot.put("isCriticalState", isCriticalState(userId));
        snapshot.put("updatedAt", state.getUpdatedAt());

        return snapshot;
    }

    /**
     * Decay energy over time (called periodically)
     */
    public void decayEnergy(Long userId, int decayAmount) {
        CognitiveState state = getOrCreateState(userId);

        state.setEnergyLevel(Math.max(10, state.getEnergyLevel() - decayAmount));
        state.setUpdatedAt(LocalDateTime.now());

        stateRepository.save(state);
        log.debug("Energy decayed for user {} to {}", userId, state.getEnergyLevel());
    }

    /**
     * Recharge energy (after successful cognitive work)
     */
    public void rechargeEnergy(Long userId, int amount) {
        CognitiveState state = getOrCreateState(userId);

        state.setEnergyLevel(Math.min(100, state.getEnergyLevel() + amount));
        state.setUpdatedAt(LocalDateTime.now());

        stateRepository.save(state);
        log.debug("Energy recharged for user {} to {}", userId, state.getEnergyLevel());
    }
}

