package Future.Jarvis.cognition;

import Future.Jarvis.entities.CognitiveEvent;
import Future.Jarvis.entities.Goal;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Cognitive Observability System for Stage 4: Advanced Logging
 * Provides comprehensive tracing of cognitive decisions, planning, and reflections.
 */
@Slf4j
@Service
public class CognitiveObservabilityService {

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Log a cognitive loop cycle
     */
    public void logCognitiveCycle(Long userId, Map<String, Object> cycleData) {
        Map<String, Object> logEntry = new HashMap<>();
        logEntry.put("timestamp", LocalDateTime.now());
        logEntry.put("userId", userId);
        logEntry.put("cycleType", "FULL_CYCLE");
        logEntry.putAll(cycleData);

        log.info("COGNITIVE_CYCLE: {}", toJson(logEntry));
    }

    /**
     * Log observation phase
     */
    public void logObservationPhase(Long userId, Map<String, Object> observations) {
        log.info("OBSERVATION_PHASE [user={}]: {}", userId, toJson(observations));
    }

    /**
     * Log analysis phase
     */
    public void logAnalysisPhase(Long userId, Map<String, Object> analysis) {
        log.info("ANALYSIS_PHASE [user={}]: {}", userId, toJson(analysis));
    }

    /**
     * Log planning phase
     */
    public void logPlanningPhase(Long userId, Map<String, Object> plan) {
        log.info("PLANNING_PHASE [user={}]: {}", userId, toJson(plan));
    }

    /**
     * Log execution phase
     */
    public void logExecutionPhase(Long userId, Map<String, Object> execution) {
        log.info("EXECUTION_PHASE [user={}]: {}", userId, toJson(execution));
    }

    /**
     * Log reflection phase
     */
    public void logReflectionPhase(Long userId, Map<String, Object> reflection) {
        log.info("REFLECTION_PHASE [user={}]: {}", userId, toJson(reflection));
    }

    /**
     * Log memory retrieval
     */
    public void logMemoryRetrieval(Long userId, String query, int resultCount) {
        Map<String, Object> logEntry = new HashMap<>();
        logEntry.put("timestamp", LocalDateTime.now());
        logEntry.put("userId", userId);
        logEntry.put("query", query);
        logEntry.put("resultCount", resultCount);

        log.debug("MEMORY_RETRIEVAL: {}", toJson(logEntry));
    }

    /**
     * Log planning decision
     */
    public void logPlanningDecision(Long userId, String goalId, Map<String, Object> decision) {
        Map<String, Object> logEntry = new HashMap<>();
        logEntry.put("timestamp", LocalDateTime.now());
        logEntry.put("userId", userId);
        logEntry.put("goalId", goalId);
        logEntry.putAll(decision);

        log.info("PLANNING_DECISION: {}", toJson(logEntry));
    }

    /**
     * Log autonomous execution candidate
     */
    public void logAutonomousExecutionCandidate(Long userId, String actionType, Double confidence) {
        Map<String, Object> logEntry = new HashMap<>();
        logEntry.put("timestamp", LocalDateTime.now());
        logEntry.put("userId", userId);
        logEntry.put("actionType", actionType);
        logEntry.put("confidence", confidence);

        log.info("AUTONOMOUS_EXECUTION_CANDIDATE: {}", toJson(logEntry));
    }

    /**
     * Log goal creation
     */
    public void logGoalCreated(Long userId, Goal goal) {
        Map<String, Object> logEntry = new HashMap<>();
        logEntry.put("timestamp", LocalDateTime.now());
        logEntry.put("userId", userId);
        logEntry.put("goalId", goal.getId());
        logEntry.put("objective", goal.getObjective());
        logEntry.put("priority", goal.getPriority());

        log.info("GOAL_CREATED: {}", toJson(logEntry));
    }

    /**
     * Log goal progress update
     */
    public void logGoalProgressUpdate(Long userId, Long goalId, Integer progress) {
        Map<String, Object> logEntry = new HashMap<>();
        logEntry.put("timestamp", LocalDateTime.now());
        logEntry.put("userId", userId);
        logEntry.put("goalId", goalId);
        logEntry.put("progressPercentage", progress);

        log.info("GOAL_PROGRESS_UPDATE: {}", toJson(logEntry));
    }

    /**
     * Log goal completed
     */
    public void logGoalCompleted(Long userId, Goal goal) {
        Map<String, Object> logEntry = new HashMap<>();
        logEntry.put("timestamp", LocalDateTime.now());
        logEntry.put("userId", userId);
        logEntry.put("goalId", goal.getId());
        logEntry.put("objective", goal.getObjective());
        logEntry.put("executionCount", goal.getExecutionCount());
        logEntry.put("createdAt", goal.getCreatedAt());
        logEntry.put("completedAt", goal.getCompletedAt());

        log.info("GOAL_COMPLETED: {}", toJson(logEntry));
    }

    /**
     * Log goal failed
     */
    public void logGoalFailed(Long userId, Goal goal) {
        Map<String, Object> logEntry = new HashMap<>();
        logEntry.put("timestamp", LocalDateTime.now());
        logEntry.put("userId", userId);
        logEntry.put("goalId", goal.getId());
        logEntry.put("objective", goal.getObjective());
        logEntry.put("obstacle", goal.getCurrentObstacles());

        log.warn("GOAL_FAILED: {}", toJson(logEntry));
    }

    /**
     * Log event published
     */
    public void logEventPublished(Long userId, CognitiveEvent event) {
        Map<String, Object> logEntry = new HashMap<>();
        logEntry.put("timestamp", LocalDateTime.now());
        logEntry.put("userId", userId);
        logEntry.put("eventId", event.getId());
        logEntry.put("eventType", event.getEventType());
        logEntry.put("eventName", event.getEventName());
        logEntry.put("priority", event.getPriority());

        log.info("EVENT_PUBLISHED: {}", toJson(logEntry));
    }

    /**
     * Log event processing
     */
    public void logEventProcessing(Long userId, CognitiveEvent event, Map<String, Object> decisions) {
        Map<String, Object> logEntry = new HashMap<>();
        logEntry.put("timestamp", LocalDateTime.now());
        logEntry.put("userId", userId);
        logEntry.put("eventId", event.getId());
        logEntry.put("eventType", event.getEventType());
        logEntry.put("decisions", decisions);

        log.info("EVENT_PROCESSING: {}", toJson(logEntry));
    }

    /**
     * Log reflection insights
     */
    public void logReflectionInsight(Long userId, Long goalId, Map<String, Object> insight) {
        Map<String, Object> logEntry = new HashMap<>();
        logEntry.put("timestamp", LocalDateTime.now());
        logEntry.put("userId", userId);
        logEntry.put("goalId", goalId);
        logEntry.putAll(insight);

        log.info("REFLECTION_INSIGHT: {}", toJson(logEntry));
    }

    /**
     * Log state update
     */
    public void logStateUpdate(Long userId, String stateChange, Object oldValue, Object newValue) {
        Map<String, Object> logEntry = new HashMap<>();
        logEntry.put("timestamp", LocalDateTime.now());
        logEntry.put("userId", userId);
        logEntry.put("stateChange", stateChange);
        logEntry.put("oldValue", oldValue);
        logEntry.put("newValue", newValue);

        log.debug("STATE_UPDATE: {}", toJson(logEntry));
    }

    /**
     * Log reasoning trace
     */
    public void logReasoningTrace(Long userId, String decisionContext, String reasoning, Object conclusion) {
        Map<String, Object> logEntry = new HashMap<>();
        logEntry.put("timestamp", LocalDateTime.now());
        logEntry.put("userId", userId);
        logEntry.put("context", decisionContext);
        logEntry.put("reasoning", reasoning);
        logEntry.put("conclusion", conclusion);

        log.info("REASONING_TRACE: {}", toJson(logEntry));
    }

    /**
     * Log cognitive load
     */
    public void logCognitiveLoad(Long userId, Double load, String rationale) {
        Map<String, Object> logEntry = new HashMap<>();
        logEntry.put("timestamp", LocalDateTime.now());
        logEntry.put("userId", userId);
        logEntry.put("cognitiveLoad", load);
        logEntry.put("rationale", rationale);

        log.debug("COGNITIVE_LOAD: {}", toJson(logEntry));
    }

    /**
     * Log error in cognitive processing
     */
    public void logCognitiveError(Long userId, String phase, String errorMessage, Exception exception) {
        Map<String, Object> logEntry = new HashMap<>();
        logEntry.put("timestamp", LocalDateTime.now());
        logEntry.put("userId", userId);
        logEntry.put("phase", phase);
        logEntry.put("error", errorMessage);

        log.error("COGNITIVE_ERROR: {}", toJson(logEntry), exception);
    }

    /**
     * Convert object to JSON string
     */
    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return obj.toString();
        }
    }
}

