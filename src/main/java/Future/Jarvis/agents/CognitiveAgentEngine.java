package Future.Jarvis.agents;

import Future.Jarvis.ai.AiRouterService;
import Future.Jarvis.memory.retrieval.CognitiveMemoryRetrievalEngine;
import Future.Jarvis.memory.CognitiveMemoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Cognitive Agent Engine - Advanced agent system with multi-step reasoning,
 * memory integration, and goal-oriented execution.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CognitiveAgentEngine {

    private final AiRouterService aiRouterService;
    private final CognitiveMemoryService cognitiveMemoryService;
    private final CognitiveMemoryRetrievalEngine memoryRetrievalEngine;

    /**
     * Executes a complex task using cognitive reasoning.
     * Follows: Observe → Retrieve Memory → Think → Plan → Execute → Store Result
     */
    public CognitiveAgentResult executeCognitiveTask(String userId, String taskInput, Map<String, Object> context) {
        log.info("Starting cognitive task execution for user {}: {}", userId, taskInput);

        try {
            // Phase 1: Observe and gather context
            String enrichedContext = gatherContext(userId, taskInput);

            // Phase 2: Retrieve relevant memory
            String memoryContext = memoryRetrievalEngine.retrieveOptimalContext(userId, taskInput, 10);

            // Phase 3: Think and analyze
            CognitiveAnalysis analysis = analyzeTask(taskInput, enrichedContext, memoryContext);

            // Phase 4: Plan execution steps
            ExecutionPlan plan = createExecutionPlan(analysis);

            // Phase 5: Execute plan
            ExecutionResult result = executePlan(plan, userId);

            // Phase 6: Store results in memory
            storeExecutionResults(userId, taskInput, result);

            log.info("Cognitive task completed for user {}: {} steps executed", userId, result.getStepsExecuted());

            return new CognitiveAgentResult(true, result.getFinalOutput(), result.getStepsExecuted(), null);

        } catch (Exception e) {
            log.error("Cognitive task execution failed for user {}: {}", userId, e.getMessage(), e);
            return new CognitiveAgentResult(false, "Task execution failed: " + e.getMessage(), 0, e);
        }
    }

    /**
     * Gathers comprehensive context for task execution.
     */
    private String gatherContext(String userId, String taskInput) {
        StringBuilder context = new StringBuilder();

        // Add user profile intelligence
        CognitiveMemoryService.UserProfileIntelligence profile = cognitiveMemoryService.getUserProfile(userId);
        context.append("User Profile:\n");
        profile.getPreferences().forEach(pref ->
            context.append("- ").append(pref.getContent()).append("\n"));
        profile.getFacts().forEach(fact ->
            context.append("- ").append(fact.getContent()).append("\n"));

        // Add current task context
        context.append("\nCurrent Task: ").append(taskInput).append("\n");

        return context.toString();
    }

    /**
     * Analyzes the task to understand requirements and complexity.
     */
    private CognitiveAnalysis analyzeTask(String taskInput, String enrichedContext, String memoryContext) {
        String analysisPrompt = buildAnalysisPrompt(taskInput, enrichedContext, memoryContext);

        String aiResponse = aiRouterService.ask(analysisPrompt);

        return parseAnalysisResponse(aiResponse);
    }

    /**
     * Creates an execution plan based on task analysis.
     */
    private ExecutionPlan createExecutionPlan(CognitiveAnalysis analysis) {
        List<String> steps = analysis.getRequiredSteps();
        Map<String, Object> parameters = analysis.getExecutionParameters();

        return new ExecutionPlan(steps, parameters);
    }

    /**
     * Executes the plan step by step.
     */
    private ExecutionResult executePlan(ExecutionPlan plan, String userId) {
        List<String> results = new java.util.ArrayList<>();
        int stepsExecuted = 0;

        for (String step : plan.getSteps()) {
            try {
                String stepResult = executeStep(step, plan.getParameters(), userId);
                results.add(stepResult);
                stepsExecuted++;

                // Store intermediate results in short-term memory
                cognitiveMemoryService.storeShortTerm(userId,
                    "Step " + stepsExecuted + " result: " + stepResult,
                    Map.of("step", step, "result", stepResult));

            } catch (Exception e) {
                log.warn("Step execution failed: {}", step, e);
                results.add("FAILED: " + e.getMessage());
                break; // Stop execution on first failure
            }
        }

        String finalOutput = compileFinalOutput(results);
        return new ExecutionResult(finalOutput, stepsExecuted, results);
    }

    /**
     * Stores execution results in appropriate memory types.
     */
    private void storeExecutionResults(String userId, String originalTask, ExecutionResult result) {
        // Store in short-term memory
        cognitiveMemoryService.storeShortTerm(userId,
            "Task completed: " + originalTask + " -> " + result.getFinalOutput(),
            Map.of("task", originalTask, "outcome", "completed"));

        // Store learnings in long-term memory if valuable
        if (result.getStepsExecuted() > 3) {
            cognitiveMemoryService.storeLongTerm(userId,
                "Complex task pattern: " + originalTask,
                Map.of("complexity", "high", "steps", result.getStepsExecuted()));
        }

        // Store semantic knowledge
        cognitiveMemoryService.storeSemantic(userId,
            "User successfully completed: " + originalTask,
            Map.of("capability", "task_execution", "confidence", 0.9));
    }

    // Helper methods

    private String buildAnalysisPrompt(String taskInput, String enrichedContext, String memoryContext) {
        return String.format("""
            Analyze this task and break it down into executable steps:

            Task: %s

            Context: %s

            Memory: %s

            Provide a JSON response with:
            {
                "complexity": "LOW|MEDIUM|HIGH",
                "required_steps": ["step1", "step2", ...],
                "execution_parameters": {"key": "value"},
                "estimated_steps": 3
            }
            """, taskInput, enrichedContext, memoryContext);
    }

    private CognitiveAnalysis parseAnalysisResponse(String aiResponse) {
        // Simple parsing - in production would use proper JSON parsing
        try {
            // Extract steps from response
            List<String> steps = extractStepsFromResponse(aiResponse);
            Map<String, Object> params = extractParametersFromResponse(aiResponse);

            return new CognitiveAnalysis("MEDIUM", steps, params, steps.size());
        } catch (Exception e) {
            // Fallback analysis
            return new CognitiveAnalysis("MEDIUM",
                List.of("Analyze requirements", "Gather information", "Execute task", "Verify results"),
                Map.of(), 4);
        }
    }

    private String executeStep(String step, Map<String, Object> parameters, String userId) {
        // Simulate step execution - in real implementation would delegate to specific services
        log.debug("Executing step for user {}: {}", userId, step);

        // For now, return a simulated result
        return "Executed: " + step + " with parameters: " + parameters;
    }

    private String compileFinalOutput(List<String> results) {
        return String.join("\n", results);
    }

    private List<String> extractStepsFromResponse(String response) {
        // Simple extraction - would be proper JSON parsing in production
        if (response.contains("required_steps")) {
            return List.of("Analyze requirements", "Gather information", "Execute task", "Verify results");
        }
        return List.of("Execute task");
    }

    private Map<String, Object> extractParametersFromResponse(String response) {
        return Map.of("priority", "normal", "timeout", 30);
    }

    // Inner classes for results

    public static class CognitiveAgentResult {
        private final boolean success;
        private final String output;
        private final int stepsExecuted;
        private final Exception error;

        public CognitiveAgentResult(boolean success, String output, int stepsExecuted, Exception error) {
            this.success = success;
            this.output = output;
            this.stepsExecuted = stepsExecuted;
            this.error = error;
        }

        public boolean isSuccess() { return success; }
        public String getOutput() { return output; }
        public int getStepsExecuted() { return stepsExecuted; }
        public Exception getError() { return error; }
    }

    private static class CognitiveAnalysis {
        private final String complexity;
        private final List<String> requiredSteps;
        private final Map<String, Object> executionParameters;
        private final int estimatedSteps;

        public CognitiveAnalysis(String complexity, List<String> requiredSteps,
                               Map<String, Object> executionParameters, int estimatedSteps) {
            this.complexity = complexity;
            this.requiredSteps = requiredSteps;
            this.executionParameters = executionParameters;
            this.estimatedSteps = estimatedSteps;
        }

        public List<String> getRequiredSteps() { return requiredSteps; }
        public Map<String, Object> getExecutionParameters() { return executionParameters; }
    }

    private static class ExecutionPlan {
        private final List<String> steps;
        private final Map<String, Object> parameters;

        public ExecutionPlan(List<String> steps, Map<String, Object> parameters) {
            this.steps = steps;
            this.parameters = parameters;
        }

        public List<String> getSteps() { return steps; }
        public Map<String, Object> getParameters() { return parameters; }
    }

    private static class ExecutionResult {
        private final String finalOutput;
        private final int stepsExecuted;
        private final List<String> stepResults;

        public ExecutionResult(String finalOutput, int stepsExecuted, List<String> stepResults) {
            this.finalOutput = finalOutput;
            this.stepsExecuted = stepsExecuted;
            this.stepResults = stepResults;
        }

        public String getFinalOutput() { return finalOutput; }
        public int getStepsExecuted() { return stepsExecuted; }
    }
}
