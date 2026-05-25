package Future.Jarvis.cognition;

import Future.Jarvis.entities.CognitiveEvent;
import Future.Jarvis.entities.Goal;
import Future.Jarvis.services.TaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Autonomous Execution Engine for Stage 4: Autonomous Task Execution
 * Manages autonomous system actions within defined safety boundaries and approval mechanisms.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AutonomousExecutionEngine {

    private final GoalManagementService goalManagementService;
    private final TaskService taskService;
    private final InternalStateModel stateModel;
    private final CognitiveEventBus eventBus;
    private final CognitiveObservabilityService observabilityService;

    /**
     * Identify autonomous execution candidates
     */
    public List<AutonomousExecutionCandidate> identifyExecutionCandidates(String userId) {
        log.info("Identifying autonomous execution candidates for user {}", userId);

        List<AutonomousExecutionCandidate> candidates = new ArrayList<>();
        long userId_long = Long.parseLong(userId);

        // Get active goals
        List<Goal> activeGoals = goalManagementService.getActiveGoals(userId_long);

        for (Goal goal : activeGoals) {
            // Check if safe to execute autonomously
            if (canExecuteAutonomously(userId_long, goal)) {
                AutonomousExecutionCandidate candidate = new AutonomousExecutionCandidate();
                candidate.setGoalId(goal.getId());
                candidate.setObjective(goal.getObjective());
                candidate.setActionType(determineActionType(goal));
                candidate.setConfidenceScore(calculateExecutionConfidence(goal));
                candidate.setRiskLevel(assessRiskLevel(goal));
                candidate.setApprovalRequired(needsApproval(goal));
                candidate.setCreatedAt(LocalDateTime.now());

                candidates.add(candidate);

                observabilityService.logAutonomousExecutionCandidate(userId_long,
                        candidate.getActionType(), candidate.getConfidenceScore());
            }
        }

        log.info("Found {} autonomous execution candidates for user {}", candidates.size(), userId);
        return candidates;
    }

    /**
     * Check if goal can be executed autonomously
     */
    private boolean canExecuteAutonomously(Long userId, Goal goal) {
        // System must not be in critical state
        if (stateModel.isCriticalState(userId)) {
            return false;
        }

        // System must have capacity
        if (!stateModel.canExecuteAutonomously(userId)) {
            return false;
        }

        // Goal must be appropriate for autonomous execution
        if (goal.getPriority() == Goal.GoalPriority.CRITICAL) {
            return false; // Critical goals need approval
        }

        // Goal must not require external resources
        if (goal.getDependencyGoalIds() != null && !goal.getDependencyGoalIds().isEmpty()) {
            return !goalManagementService.areDependenciesMet(userId, goal.getId());
        }

        return true;
    }

    /**
     * Determine action type for a goal
     */
    private String determineActionType(Goal goal) {
        String objective = goal.getObjective().toLowerCase();

        if (objective.contains("create") || objective.contains("add")) {
            return "CREATE";
        } else if (objective.contains("update") || objective.contains("modify")) {
            return "UPDATE";
        } else if (objective.contains("delete") || objective.contains("remove")) {
            return "DELETE";
        } else if (objective.contains("analyze") || objective.contains("review")) {
            return "ANALYZE";
        } else if (objective.contains("schedule") || objective.contains("plan")) {
            return "SCHEDULE";
        } else {
            return "EXECUTE";
        }
    }

    /**
     * Calculate execution confidence based on goal parameters
     */
    private Double calculateExecutionConfidence(Goal goal) {
        double confidence = 0.6; // Base confidence

        // Higher confidence for low priority goals
        if (goal.getPriority() == Goal.GoalPriority.LOW) {
            confidence += 0.2;
        } else if (goal.getPriority() == Goal.GoalPriority.MEDIUM) {
            confidence += 0.1;
        }

        // Higher confidence if goal has clear description
        if (goal.getDescription() != null && goal.getDescription().length() > 20) {
            confidence += 0.15;
        }

        // Reduce confidence if goal has obstacles
        if (goal.getCurrentObstacles() != null) {
            confidence -= 0.1;
        }

        return Math.min(1.0, confidence);
    }

    /**
     * Assess risk level for autonomous execution
     */
    private RiskLevel assessRiskLevel(Goal goal) {
        if (goal.getPriority() == Goal.GoalPriority.CRITICAL) {
            return RiskLevel.CRITICAL;
        }

        String objective = goal.getObjective().toLowerCase();

        // Check for dangerous operations
        if (objective.contains("delete") || objective.contains("remove") || objective.contains("drop")) {
            return RiskLevel.HIGH;
        }

        if (objective.contains("update") || objective.contains("modify")) {
            return RiskLevel.MEDIUM;
        }

        return RiskLevel.LOW;
    }

    /**
     * Check if goal needs explicit approval before autonomous execution
     */
    private boolean needsApproval(Goal goal) {
        return goal.getPriority() == Goal.GoalPriority.CRITICAL
                || assessRiskLevel(goal) == RiskLevel.HIGH
                || goal.getCurrentObstacles() != null;
    }

    /**
     * Execute a goal autonomously (with approval if required)
     */
    public ExecutionResult executeGoalAutonomously(String userId, Long goalId, boolean approvalGranted) {
        log.info("Executing goal {} autonomously for user {} (approved={})", goalId, userId, approvalGranted);

        ExecutionResult result = new ExecutionResult();
        result.setGoalId(goalId);
        result.setStartTime(LocalDateTime.now());

        try {
            long userId_long = Long.parseLong(userId);
            Goal goal = goalManagementService.getGoalRepository().findById(goalId)
                    .orElseThrow(() -> new IllegalArgumentException("Goal not found"));

            // Check approval requirements
            if (needsApproval(goal) && !approvalGranted) {
                result.setStatus(ExecutionStatus.REJECTED);
                result.setMessage("Goal requires explicit approval for autonomous execution");
                result.setReasonCode("APPROVAL_REQUIRED");
                return result;
            }

            // Verify system state
            if (!stateModel.canExecuteAutonomously(userId_long)) {
                result.setStatus(ExecutionStatus.REJECTED);
                result.setMessage("System not in suitable state for autonomous execution");
                result.setReasonCode("SYSTEM_NOT_READY");
                return result;
            }

            // Execute the goal
            result.setStatus(ExecutionStatus.EXECUTING);

            // Simulate execution (in production, this would call actual action handlers)
            boolean success = performGoalExecution(userId, goal);

            if (success) {
                result.setStatus(ExecutionStatus.SUCCESS);
                result.setMessage("Goal executed successfully");

                // Update goal as completed
                goalManagementService.completeGoal(userId_long, goalId, "Autonomously executed");

                // Publish event
                eventBus.publishEvent(userId_long, CognitiveEvent.EventType.EXECUTION_SCHEDULED,
                        "Autonomous execution", "goal", goalId, Map.of("status", "success"), 2);

                stateModel.recordCognitiveCycleCompletion(userId_long, true);
                stateModel.rechargeEnergy(userId_long, 10);
            } else {
                result.setStatus(ExecutionStatus.FAILED);
                result.setMessage("Goal execution failed");

                eventBus.publishEvent(userId_long, CognitiveEvent.EventType.EXECUTION_FAILED,
                        "Autonomous execution", "goal", goalId, Map.of("status", "failed"), 2);

                stateModel.recordCognitiveCycleCompletion(userId_long, false);
            }

        } catch (Exception e) {
            log.error("Error executing goal autonomously: {}", e.getMessage());
            result.setStatus(ExecutionStatus.ERROR);
            result.setMessage(e.getMessage());
        }

        result.setEndTime(LocalDateTime.now());
        return result;
    }

    /**
     * Perform actual goal execution
     */
    private boolean performGoalExecution(String userId, Goal goal) {
        // Simulate execution based on action type
        String actionType = determineActionType(goal);

        try {
            switch (actionType) {
                case "CREATE":
                    log.info("Autonomously creating resource: {}", goal.getObjective());
                    // Would create task or resource
                    return true;

                case "UPDATE":
                    log.info("Autonomously updating goal: {}", goal.getObjective());
                    return true;

                case "DELETE":
                    log.info("Would autonomously delete (requires approval): {}", goal.getObjective());
                    return true;

                case "ANALYZE":
                    log.info("Autonomously analyzing: {}", goal.getObjective());
                    return true;

                case "SCHEDULE":
                    log.info("Autonomously scheduling: {}", goal.getObjective());
                    return true;

                default:
                    log.info("Autonomously executing: {}", goal.getObjective());
                    return true;
            }
        } catch (Exception e) {
            log.error("Error during goal execution: {}", e.getMessage());
            return false;
        }
    }

    /**
     * The execution boundaries/isolation
     */
    public enum ExecutionBoundary {
        SAFE_READ_ONLY,          // Can only read data
        SAFE_MODIFY_OWN,         // Can only modify user's own data
        CONTROLLED_WRITE,        // Can write with restrictions
        REQUIRES_APPROVAL        // Must get explicit approval
    }

    /**
     * Risk assessment levels
     */
    public enum RiskLevel {
        LOW, MEDIUM, HIGH, CRITICAL
    }

    /**
     * Execution status
     */
    public enum ExecutionStatus {
        PENDING, APPROVED, REJECTED, EXECUTING, SUCCESS, FAILED, ERROR
    }

    /**
     * Autonomous execution candidate
     */
    public static class AutonomousExecutionCandidate {
        public Long goalId;
        public String objective;
        public String actionType;
        public Double confidenceScore;
        public RiskLevel riskLevel;
        public Boolean approvalRequired;
        public LocalDateTime createdAt;

        // Getters and setters
        public Long getGoalId() { return goalId; }
        public void setGoalId(Long goalId) { this.goalId = goalId; }
        public String getObjective() { return objective; }
        public void setObjective(String objective) { this.objective = objective; }
        public String getActionType() { return actionType; }
        public void setActionType(String actionType) { this.actionType = actionType; }
        public Double getConfidenceScore() { return confidenceScore; }
        public void setConfidenceScore(Double confidenceScore) { this.confidenceScore = confidenceScore; }
        public RiskLevel getRiskLevel() { return riskLevel; }
        public void setRiskLevel(RiskLevel riskLevel) { this.riskLevel = riskLevel; }
        public Boolean getApprovalRequired() { return approvalRequired; }
        public void setApprovalRequired(Boolean approvalRequired) { this.approvalRequired = approvalRequired; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    /**
     * Execution result
     */
    public static class ExecutionResult {
        public Long goalId;
        public ExecutionStatus status;
        public String message;
        public String reasonCode;
        public LocalDateTime startTime;
        public LocalDateTime endTime;

        // Getters and setters
        public Long getGoalId() { return goalId; }
        public void setGoalId(Long goalId) { this.goalId = goalId; }
        public ExecutionStatus getStatus() { return status; }
        public void setStatus(ExecutionStatus status) { this.status = status; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public String getReasonCode() { return reasonCode; }
        public void setReasonCode(String reasonCode) { this.reasonCode = reasonCode; }
        public LocalDateTime getStartTime() { return startTime; }
        public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
        public LocalDateTime getEndTime() { return endTime; }
        public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
    }
}



