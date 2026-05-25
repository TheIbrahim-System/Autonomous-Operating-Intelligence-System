package Future.Jarvis.services;

import Future.Jarvis.agents.CognitiveAgentEngine;
import Future.Jarvis.dtos.TaskDto;
import Future.Jarvis.memory.CognitiveMemoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Multi-Step Task Execution Engine - Handles complex tasks that require
 * multiple steps, dependencies, and intermediate state management.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MultiStepTaskExecutionEngine {

    private final TaskService taskService;
    private final CognitiveAgentEngine cognitiveAgentEngine;
    private final CognitiveMemoryService cognitiveMemoryService;

    /**
     * Executes a complex multi-step task.
     */
    public MultiStepExecutionResult executeComplexTask(String userId, String taskDescription, Map<String, Object> parameters) {
        log.info("Starting multi-step task execution for user {}: {}", userId, taskDescription);

        List<ExecutionStep> steps = new ArrayList<>();
        List<String> results = new ArrayList<>();
        boolean success = true;

        try {
            // Step 1: Analyze and decompose task
            ExecutionStep analysisStep = new ExecutionStep("analyze", "Analyze task requirements", parameters);
            String analysisResult = cognitiveAgentEngine.executeCognitiveTask(userId, taskDescription, parameters).getOutput();
            analysisStep.setResult(analysisResult);
            steps.add(analysisStep);
            results.add("Analysis: " + analysisResult);

            // Step 2: Create subtasks if needed
            if (shouldCreateSubtasks(analysisResult)) {
                ExecutionStep subtaskStep = new ExecutionStep("decompose", "Create subtasks", parameters);
                List<String> subtasks = decomposeIntoSubtasks(analysisResult);

                for (String subtask : subtasks) {
                    TaskDto subTaskDto = new TaskDto();
                    subTaskDto.setTitle(subtask);
                    subTaskDto.setDescription("Subtask of: " + taskDescription);
                    taskService.createTask(subTaskDto, Long.valueOf(userId));

                    // Store subtask creation in memory
                    cognitiveMemoryService.storeShortTerm(userId,
                        "Created subtask: " + subtask,
                        Map.of("parentTask", taskDescription, "subtask", subtask));
                }

                subtaskStep.setResult("Created " + subtasks.size() + " subtasks");
                steps.add(subtaskStep);
                results.add("Subtasks created: " + subtasks.size());
            }

            // Step 3: Execute main task logic
            ExecutionStep executionStep = new ExecutionStep("execute", "Execute main task logic", parameters);
            String executionResult = executeTaskLogic(userId, taskDescription, analysisResult);
            executionStep.setResult(executionResult);
            steps.add(executionStep);
            results.add("Execution: " + executionResult);

            // Step 4: Verify and finalize
            ExecutionStep verificationStep = new ExecutionStep("verify", "Verify task completion", parameters);
            String verificationResult = verifyTaskCompletion(userId, taskDescription, executionResult);
            verificationStep.setResult(verificationResult);
            steps.add(verificationStep);
            results.add("Verification: " + verificationResult);

            // Store successful completion
            cognitiveMemoryService.storeLongTerm(userId,
                "Successfully completed complex task: " + taskDescription,
                Map.of("steps", steps.size(), "complexity", "high"));

        } catch (Exception e) {
            log.error("Multi-step task execution failed for user {}: {}", userId, e.getMessage(), e);
            success = false;
            results.add("FAILED: " + e.getMessage());
        }

        String finalResult = String.join(" | ", results);
        log.info("Multi-step task {} for user {}: {} steps, success={}",
                taskDescription, userId, steps.size(), success);

        return new MultiStepExecutionResult(success, finalResult, steps.size(), steps);
    }

    /**
     * Determines if a task should be decomposed into subtasks.
     */
    private boolean shouldCreateSubtasks(String analysisResult) {
        // Simple heuristic - in production would use AI analysis
        return analysisResult.toLowerCase().contains("multiple") ||
               analysisResult.toLowerCase().contains("several") ||
               analysisResult.length() > 200;
    }

    /**
     * Decomposes a complex task into subtasks.
     */
    private List<String> decomposeIntoSubtasks(String analysisResult) {
        List<String> subtasks = new ArrayList<>();

        // Simple decomposition - split by sentences or keywords
        String[] parts = analysisResult.split("\\.|\n|;");

        for (int i = 0; i < Math.min(parts.length, 5); i++) {
            String part = parts[i].trim();
            if (!part.isEmpty() && part.length() > 10) {
                subtasks.add("Subtask " + (i + 1) + ": " + part);
            }
        }

        // Ensure at least one subtask
        if (subtasks.isEmpty()) {
            subtasks.add("Execute main task component");
        }

        return subtasks;
    }

    /**
     * Executes the main task logic.
     */
    private String executeTaskLogic(String userId, String taskDescription, String analysis) {
        // Delegate to cognitive agent for actual execution
        return cognitiveAgentEngine.executeCognitiveTask(userId, taskDescription, Map.of("analysis", analysis)).getOutput();
    }

    /**
     * Verifies task completion.
     */
    private String verifyTaskCompletion(String userId, String taskDescription, String executionResult) {
        // Simple verification - check if execution produced results
        if (executionResult != null && !executionResult.isEmpty()) {
            return "Task completed successfully with results";
        } else {
            return "Task completed but no results produced";
        }
    }

    // Inner classes

    public static class MultiStepExecutionResult {
        private final boolean success;
        private final String finalResult;
        private final int stepsExecuted;
        private final List<ExecutionStep> steps;

        public MultiStepExecutionResult(boolean success, String finalResult, int stepsExecuted, List<ExecutionStep> steps) {
            this.success = success;
            this.finalResult = finalResult;
            this.stepsExecuted = stepsExecuted;
            this.steps = steps;
        }

        public boolean isSuccess() { return success; }
        public String getFinalResult() { return finalResult; }
        public int getStepsExecuted() { return stepsExecuted; }
        public List<ExecutionStep> getSteps() { return steps; }
    }

    public static class ExecutionStep {
        private final String id;
        private final String description;
        private final Map<String, Object> parameters;
        private String result;

        public ExecutionStep(String id, String description, Map<String, Object> parameters) {
            this.id = id;
            this.description = description;
            this.parameters = parameters;
        }

        public void setResult(String result) { this.result = result; }

        public String getId() { return id; }
        public String getDescription() { return description; }
        public Map<String, Object> getParameters() { return parameters; }
        public String getResult() { return result; }
    }
}
