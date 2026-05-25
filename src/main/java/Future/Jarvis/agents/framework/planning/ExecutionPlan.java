package Future.Jarvis.agents.framework.planning;

import lombok.*;

import java.util.*;

/**
 * Execution Plan
 * Defines a structured plan for goal achievement across one or more agents
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExecutionPlan {

    private String planId;
    private String goalDescription;
    private String primaryAgentId;
    private List<String> involvedAgents;
    private List<PlanStep> steps;
    private Map<String, Object> context;
    
    // Plan state
    private PlanStatus status;
    private Integer currentStepIndex;
    private Double progressPercentage;
    
    // Plan properties
    private Long estimatedDurationMs;
    private Integer priorityLevel;
    private String decompositionStrategy;
    
    // Metadata
    private Long createdAt;
    private Long startedAt;
    private Long completedAt;
    private String completionStatus; // SUCCESS, FAILED, CANCELLED

    /**
     * Plan Step - individual action in a plan
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PlanStep {
        private Integer stepNumber;
        private String stepDescription;
        private String assignedAgentId;
        private String actionType; // RESEARCH, REASONING, EXECUTION, NEGOTIATION
        private Map<String, Object> parameters;
        private List<Integer> dependsOnSteps;
        private Long estimatedDurationMs;
        
        // Step execution
        private ExecutionStatus status;
        private String result;
        private String errorMessage;
        private Long startedAt;
        private Long completedAt;
    }

    public enum PlanStatus {
        CREATED,
        DECOMPOSED,
        NEGOTIATING,
        READY,
        EXECUTING,
        BLOCKED,
        COMPLETED,
        FAILED,
        CANCELLED
    }

    public enum ExecutionStatus {
        PENDING,
        ASSIGNED,
        EXECUTING,
        COMPLETED,
        FAILED,
        SKIPPED
    }

    /**
     * Get next pending step
     */
    public PlanStep getNextPendingStep() {
        return steps.stream()
            .filter(s -> s.getStatus() == ExecutionStatus.PENDING)
            .findFirst()
            .orElse(null);
    }

    /**
     * Mark step as completed
     */
    public void completeStep(Integer stepNumber, String result) {
        steps.stream()
            .filter(s -> s.getStepNumber().equals(stepNumber))
            .findFirst()
            .ifPresent(step -> {
                step.setStatus(ExecutionStatus.COMPLETED);
                step.setResult(result);
                step.setCompletedAt(System.currentTimeMillis());
            });
        updateProgress();
    }

    /**
     * Mark step as failed
     */
    public void failStep(Integer stepNumber, String errorMessage) {
        steps.stream()
            .filter(s -> s.getStepNumber().equals(stepNumber))
            .findFirst()
            .ifPresent(step -> {
                step.setStatus(ExecutionStatus.FAILED);
                step.setErrorMessage(errorMessage);
                step.setCompletedAt(System.currentTimeMillis());
            });
        updateProgress();
    }

    /**
     * Update plan progress
     */
    public void updateProgress() {
        long completedCount = steps.stream()
            .filter(s -> s.getStatus() == ExecutionStatus.COMPLETED)
            .count();
        this.progressPercentage = (double) completedCount / steps.size() * 100;
    }

    /**
     * Check if plan can proceed (dependencies met)
     */
    public boolean canProceed(Integer stepNumber) {
        PlanStep step = steps.stream()
            .filter(s -> s.getStepNumber().equals(stepNumber))
            .findFirst()
            .orElse(null);

        if (step == null) return false;

        return step.getDependsOnSteps().stream()
            .allMatch(depNum -> steps.stream()
                .filter(s -> s.getStepNumber().equals(depNum))
                .anyMatch(s -> s.getStatus() == ExecutionStatus.COMPLETED));
    }

    /**
     * Get plan summary
     */
    public Map<String, Object> getSummary() {
        return Map.of(
            "planId", planId,
            "goal", goalDescription,
            "status", status.toString(),
            "progress", progressPercentage,
            "totalSteps", steps.size(),
            "completedSteps", steps.stream().filter(s -> s.getStatus() == ExecutionStatus.COMPLETED).count(),
            "involvedAgents", involvedAgents
        );
    }
}
