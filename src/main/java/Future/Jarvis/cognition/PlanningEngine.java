package Future.Jarvis.cognition;

import Future.Jarvis.entities.Goal;
import Future.Jarvis.ai.AiRouterService;
import Future.Jarvis.ai.StructuredAiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Advanced Planning Engine for Stage 4: Hierarchical Planning System
 * Decomposes high-level goals into executable subtasks and creates execution plans.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlanningEngine {

    private final GoalManagementService goalManagementService;
    private final AiRouterService aiRouter;
    private final CognitiveObservabilityService observabilityService;
    private final InternalStateModel stateModel;

    /**
     * Create a decomposition plan for a goal
     */
    public DecompositionPlan decomposeGoal(String userId, Long goalId) {
        log.info("Decomposing goal {} for user {}", goalId, userId);

        Goal goal = goalManagementService.getGoalRepository().findById(goalId)
                .orElseThrow(() -> new IllegalArgumentException("Goal not found"));

        DecompositionPlan plan = new DecompositionPlan();
        plan.setOriginalGoalId(goalId);
        plan.setOriginalObjective(goal.getObjective());
        plan.setCreatedAt(System.currentTimeMillis());

        try {
            // Phase 1: Ask AI to decompose
            String decompositionPrompt = buildDecompositionPrompt(goal);
            String responseText = aiRouter.ask(decompositionPrompt);

            if (responseText != null && !responseText.isEmpty()) {
                List<ExecutablePlan> subtasks = parseSubtasks(responseText);
                plan.setSubtasks(subtasks);
                plan.setStatus("GENERATED");
                plan.setSubtaskCount(subtasks.size());

                // Log planning decision
                observabilityService.logPlanningDecision(Long.parseLong(userId), goalId.toString(),
                        Map.of("subtaskCount", subtasks.size(), "status", "GENERATED"));
            }

        } catch (Exception e) {
            log.error("Error decomposing goal {}: {}", goalId, e.getMessage());
            plan.setStatus("ERROR");
            plan.setError(e.getMessage());
        }

        return plan;
    }

    /**
     * Build decomposition prompt
     */
    private String buildDecompositionPrompt(Goal goal) {
        StringBuilder prompt = new StringBuilder();

        prompt.append("Please decompose this goal into executable subtasks:\n\n");
        prompt.append("Goal: ").append(goal.getObjective()).append("\n");
        if (goal.getDescription() != null) {
            prompt.append("Description: ").append(goal.getDescription()).append("\n");
        }
        prompt.append("Priority: ").append(goal.getPriority()).append("\n");
        prompt.append("Target Date: ").append(goal.getTargetDate() != null ? goal.getTargetDate() : "ASAP").append("\n");

        prompt.append("\nFor each subtask, provide:\n");
        prompt.append("1. Task name\n");
        prompt.append("2. Description\n");
        prompt.append("3. Estimated duration (days)\n");
        prompt.append("4. Dependencies (if any)\n");
        prompt.append("5. Success criteria\n");
        prompt.append("6. Prerequisites\n");

        return prompt.toString();
    }

    /**
     * Parse subtasks from AI response
     */
    private List<ExecutablePlan> parseSubtasks(String response) {
        List<ExecutablePlan> subtasks = new ArrayList<>();

        // Simple parsing - in production would use structured extraction
        String[] lines = response.split("\n");
        ExecutablePlan currentTask = null;

        for (String line : lines) {
            if (line.contains("Task") || line.matches("^\\d+\\..*")) {
                if (currentTask != null) {
                    subtasks.add(currentTask);
                }
                currentTask = new ExecutablePlan();
                currentTask.setName(line.replaceAll("^\\d+\\.\\s*", "").trim());
            }
        }

        if (currentTask != null) {
            subtasks.add(currentTask);
        }

        // Set estimated durations
        for (int i = 0; i < subtasks.size(); i++) {
            subtasks.get(i).setSequenceNumber(i + 1);
            subtasks.get(i).setEstimatedDurationDays(Math.max(1, (subtasks.size() - i) / 2));
        }

        return subtasks;
    }

    /**
     * Create execution order for a plan
     */
    public ExecutionSequence createExecutionSequence(String userId, DecompositionPlan plan) {
        log.info("Creating execution sequence for {} subtasks", plan.getSubtaskCount());

        ExecutionSequence sequence = new ExecutionSequence();
        sequence.setPlanId(plan.getOriginalGoalId());
        sequence.setSubtasks(plan.getSubtasks());

        try {
            // Sort by dependencies and priority
            sortByDependencies(sequence.getSubtasks());
            updateCriticalPath(sequence);

            sequence.setStatus("READY");
            observabilityService.logPlanningDecision(Long.parseLong(userId), plan.getOriginalGoalId().toString(),
                    Map.of("sequenceLength", sequence.getSubtasks().size(), "criticalPathLength", sequence.getCriticalPathLength()));

        } catch (Exception e) {
            log.error("Error creating execution sequence: {}", e.getMessage());
            sequence.setStatus("ERROR");
            sequence.setError(e.getMessage());
        }

        return sequence;
    }

    /**
     * Sort subtasks by dependencies
     */
    private void sortByDependencies(List<ExecutablePlan> subtasks) {
        // Simple topological sort simulation
        // In production, would implement full dependency graph
        subtasks.sort(Comparator.comparingInt(t -> t.getDependentTaskCount() != null ? t.getDependentTaskCount() : 0));
    }

    /**
     * Calculate critical path
     */
    private void updateCriticalPath(ExecutionSequence sequence) {
        int maxDuration = 0;
        for (ExecutablePlan task : sequence.getSubtasks()) {
            maxDuration += task.getEstimatedDurationDays() != null ? task.getEstimatedDurationDays() : 1;
        }
        sequence.setCriticalPathLength(maxDuration);
    }

    /**
     * Adapt plan based on progress
     */
    public DecompositionPlan adaptPlan(String userId, Long goalId, Integer currentProgress) {
        log.info("Adapting plan for goal {} with progress {}%", goalId, currentProgress);

        Goal goal = goalManagementService.getGoalRepository().findById(goalId)
                .orElseThrow(() -> new IllegalArgumentException("Goal not found"));

        // Re-decompose the remaining work
        Goal fragmentedGoal = Goal.builder()
                .objective(goal.getObjective() + " (Remaining " + (100 - currentProgress) + "%)")
                .description(goal.getDescription())
                .priority(goal.getPriority())
                .build();

        return decomposeGoal(userId, goalId);
    }

    /**
     * Get plan for goal
     */
    public DecompositionPlan getPlanForGoal(Long goalId) {
        // In production, would be stored and retrieved from database
        // For now, this is a placeholder
        DecompositionPlan plan = new DecompositionPlan();
        plan.setOriginalGoalId(goalId);
        return plan;
    }

    /**
     * Decomposition plan class
     */
    public static class DecompositionPlan {
        public Long originalGoalId;
        public String originalObjective;
        public List<ExecutablePlan> subtasks;
        public String status; // GENERATED, STARTED, COMPLETED, ERROR
        public Integer subtaskCount;
        public Long createdAt;
        public String error;

        // Getters and setters
        public Long getOriginalGoalId() { return originalGoalId; }
        public void setOriginalGoalId(Long originalGoalId) { this.originalGoalId = originalGoalId; }
        public String getOriginalObjective() { return originalObjective; }
        public void setOriginalObjective(String originalObjective) { this.originalObjective = originalObjective; }
        public List<ExecutablePlan> getSubtasks() { return subtasks; }
        public void setSubtasks(List<ExecutablePlan> subtasks) { this.subtasks = subtasks; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public Integer getSubtaskCount() { return subtaskCount; }
        public void setSubtaskCount(Integer subtaskCount) { this.subtaskCount = subtaskCount; }
        public Long getCreatedAt() { return createdAt; }
        public void setCreatedAt(Long createdAt) { this.createdAt = createdAt; }
        public String getError() { return error; }
        public void setError(String error) { this.error = error; }
    }

    /**
     * Executable plan for a subtask
     */
    public static class ExecutablePlan {
        public String name;
        public String description;
        public Integer estimatedDurationDays;
        public Integer sequenceNumber;
        public String dependencies;
        public String successCriteria;
        public Integer dependentTaskCount;

        // Getters and setters
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public Integer getEstimatedDurationDays() { return estimatedDurationDays; }
        public void setEstimatedDurationDays(Integer estimatedDurationDays) { this.estimatedDurationDays = estimatedDurationDays; }
        public Integer getSequenceNumber() { return sequenceNumber; }
        public void setSequenceNumber(Integer sequenceNumber) { this.sequenceNumber = sequenceNumber; }
        public String getDependencies() { return dependencies; }
        public void setDependencies(String dependencies) { this.dependencies = dependencies; }
        public String getSuccessCriteria() { return successCriteria; }
        public void setSuccessCriteria(String successCriteria) { this.successCriteria = successCriteria; }
        public Integer getDependentTaskCount() { return dependentTaskCount; }
        public void setDependentTaskCount(Integer dependentTaskCount) { this.dependentTaskCount = dependentTaskCount; }
    }

    /**
     * Execution sequence
     */
    public static class ExecutionSequence {
        public Long planId;
        public List<ExecutablePlan> subtasks;
        public String status;
        public Integer criticalPathLength;
        public Long startedAt;
        public String error;

        // Getters and setters
        public Long getPlanId() { return planId; }
        public void setPlanId(Long planId) { this.planId = planId; }
        public List<ExecutablePlan> getSubtasks() { return subtasks; }
        public void setSubtasks(List<ExecutablePlan> subtasks) { this.subtasks = subtasks; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public Integer getCriticalPathLength() { return criticalPathLength; }
        public void setCriticalPathLength(Integer criticalPathLength) { this.criticalPathLength = criticalPathLength; }
        public Long getStartedAt() { return startedAt; }
        public void setStartedAt(Long startedAt) { this.startedAt = startedAt; }
        public String getError() { return error; }
        public void setError(String error) { this.error = error; }
    }
}





