package Future.Jarvis.cognition;

import Future.Jarvis.entities.Goal;
import Future.Jarvis.memory.CognitiveMemoryService;
import Future.Jarvis.ai.AiRouterService;
import Future.Jarvis.ai.StructuredAiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Reflective Reasoning Engine for Stage 4: Self-Evaluation and Improvement
 * Allows the system to analyze its decisions, detect failures, and improve strategies.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReflectiveReasoningEngine {

    private final GoalManagementService goalManagementService;
    private final CognitiveMemoryService memoryService;
    private final AiRouterService aiRouter;
    private final CognitiveObservabilityService observabilityService;
    private final InternalStateModel stateModel;

    /**
     * Reflect on a completed goal
     */
    public ReflectionResult reflectOnGoal(String userId, Long goalId) {
        log.info("Reflecting on goal {} for user {}", goalId, userId);

        Goal goal = goalManagementService.getGoalRepository().findById(goalId)
                .orElseThrow(() -> new IllegalArgumentException("Goal not found"));

        ReflectionResult result = new ReflectionResult();
        result.setGoalId(goalId);
        result.setObjective(goal.getObjective());

        try {
            // Phase 1: Gather data about goal execution
            Map<String, Object> executionData = gatherExecutionData(goal);
            result.setExecutionData(executionData);

            // Phase 2: Ask AI for analysis
            String reflectionPrompt = buildReflectionPrompt(goal, executionData);
            String aiAnalysisText = aiRouter.ask(reflectionPrompt);
            StructuredAiResponse aiAnalysis = null;

            if (aiAnalysisText != null) {
                result.setAiInsights(aiAnalysisText);
            }

            // Phase 3: Generate reflection insights
            Map<String, Object> insights = generateReflectionInsights(goal, executionData);
            result.setInsights(insights);

            // Phase 4: Store reflection in memory
            String reflectionKey = "Reflection on goal: " + goal.getObjective();
            memoryService.storeLongTerm(userId, reflectionKey, insights);

            observabilityService.logReflectionInsight(Long.parseLong(userId), goalId, insights);

            log.info("Reflection complete for goal {}", goalId);
            return result;

        } catch (Exception e) {
            log.error("Error during reflection on goal {}: {}", goalId, e.getMessage());
            result.setError(e.getMessage());
            return result;
        }
    }

    /**
     * Gather execution data for a goal
     */
    private Map<String, Object> gatherExecutionData(Goal goal) {
        Map<String, Object> data = new HashMap<>();

        data.put("objective", goal.getObjective());
        data.put("status", goal.getStatus());
        data.put("priority", goal.getPriority());
        data.put("createdAt", goal.getCreatedAt());
        data.put("completedAt", goal.getCompletedAt());
        data.put("timeSpentDays", goal.getCompletedAt() != null
                ? Math.abs(java.time.temporal.ChronoUnit.DAYS.between(goal.getCreatedAt(), goal.getCompletedAt()))
                : 0);
        data.put("executionCount", goal.getExecutionCount());
        data.put("finalProgress", goal.getProgressPercentage());
        data.put("obstacles", goal.getCurrentObstacles());

        return data;
    }

    /**
     * Build a reflection prompt for AI analysis
     */
    private String buildReflectionPrompt(Goal goal, Map<String, Object> executionData) {
        StringBuilder prompt = new StringBuilder();

        prompt.append("Reflect on this goal and provide insights:\n\n");
        prompt.append("Goal: ").append(goal.getObjective()).append("\n");
        prompt.append("Description: ").append(goal.getDescription() != null ? goal.getDescription() : "N/A").append("\n");
        prompt.append("Status: ").append(goal.getStatus()).append("\n");
        prompt.append("Priority: ").append(goal.getPriority()).append("\n");
        prompt.append("Execution Count: ").append(goal.getExecutionCount()).append("\n");
        prompt.append("Final Progress: ").append(goal.getProgressPercentage()).append("%\n");

        if (goal.getCurrentObstacles() != null) {
            prompt.append("Obstacles Faced: ").append(goal.getCurrentObstacles()).append("\n");
        }

        prompt.append("\nPlease provide:\n");
        prompt.append("1. Assessment of success/failure\n");
        prompt.append("2. Key factors that contributed to the outcome\n");
        prompt.append("3. Lessons learned\n");
        prompt.append("4. Recommendations for similar future goals\n");

        return prompt.toString();
    }

    /**
     * Generate reflection insights
     */
    private Map<String, Object> generateReflectionInsights(Goal goal, Map<String, Object> executionData) {
        Map<String, Object> insights = new HashMap<>();

        // Success analysis
        boolean wasSuccessful = goal.getStatus() == Goal.GoalStatus.COMPLETED;
        insights.put("wasSuccessful", wasSuccessful);
        insights.put("successRate", wasSuccessful ? 1.0 : 0.0);

        // Efficiency analysis
        Integer timeSpentDays = (Integer) executionData.get("timeSpentDays");
        insights.put("timeToCompletion", timeSpentDays);
        insights.put("timeEfficiency", calculateTimeEfficiency(goal.getPriority(), timeSpentDays));

        // Execution quality
        Integer execCount = (Integer) executionData.get("executionCount");
        Integer finalProgress = (Integer) executionData.get("finalProgress");
        double executionQuality = (execCount > 0) ? (double) finalProgress / execCount : 0;
        insights.put("executionQuality", executionQuality);

        // Pattern detection
        insights.put("persistenceLevel", calculatePersistenceLevel(execCount));
        insights.put("recommendedApproach", recommendApproachForFutureGoals(goal, wasSuccessful));

        return insights;
    }

    /**
     * Calculate time efficiency score
     */
    private Double calculateTimeEfficiency(Goal.GoalPriority priority, Integer daysSpent) {
        // Normalized efficiency based on priority
        int expectedDays = switch (priority) {
            case CRITICAL -> 1;
            case HIGH -> 3;
            case MEDIUM -> 7;
            case LOW -> 14;
        };

        return Math.min(1.0, (double) expectedDays / Math.max(1, daysSpent));
    }

    /**
     * Calculate persistence level based on execution attempts
     */
    private String calculatePersistenceLevel(Integer execCount) {
        if (execCount == null || execCount == 0) return "NO_ATTEMPTS";
        if (execCount == 1) return "SINGLE_ATTEMPT";
        if (execCount <= 3) return "MODERATE_PERSISTENCE";
        if (execCount <= 7) return "HIGH_PERSISTENCE";
        return "EXCEPTIONAL_PERSISTENCE";
    }

    /**
     * Recommend approach for future similar goals
     */
    private String recommendApproachForFutureGoals(Goal goal, boolean wasSuccessful) {
        if (wasSuccessful) {
            return "Replicate this approach for similar goals";
        } else {
            return "Reassess strategy; consider breaking into smaller subtasks";
        }
    }

    /**
     * Analyze repeated failures in a goal type
     */
    public FailureAnalysis analyzeRepeatedFailures(String userId, Goal.GoalPriority priority) {
        log.info("Analyzing repeated failures for priority {} user {}", priority, userId);

        long userId_long = Long.parseLong(userId);
        List<Goal> failedGoals = goalManagementService.getGoalsByPriority(userId_long, priority)
                .stream()
                .filter(g -> g.getStatus() == Goal.GoalStatus.FAILED)
                .collect(Collectors.toList());

        FailureAnalysis analysis = new FailureAnalysis();
        analysis.setFailureCount(failedGoals.size());
        analysis.setPriority(priority);

        if (!failedGoals.isEmpty()) {
            // Identify common obstacles
            Map<String, Integer> obstacleFrequency = new HashMap<>();
            for (Goal goal : failedGoals) {
                if (goal.getCurrentObstacles() != null) {
                    obstacleFrequency.merge(goal.getCurrentObstacles(), 1, Integer::sum);
                }
            }

            analysis.setCommonObstacles(obstacleFrequency);

            // Generate recommendations
            String recommendations = generateFailureRecommendations(failedGoals, obstacleFrequency);
            analysis.setRecommendations(recommendations);

            // Store failure pattern in memory
            String failurePattern = "Failure pattern detected for " + priority + " goals";
            memoryService.storeLongTerm(userId, failurePattern, Map.of(
                    "failures", failedGoals.size(),
                    "commonObstacles", obstacleFrequency.keySet()
            ));

            observabilityService.logReflectionInsight(userId_long, null,
                    Map.of("failurePattern", failurePattern, "count", failedGoals.size()));
        }

        return analysis;
    }

    /**
     * Generate recommendations for preventing failures
     */
    private String generateFailureRecommendations(List<Goal> failedGoals, Map<String, Integer> obstacles) {
        StringBuilder recommendations = new StringBuilder();

        recommendations.append("Recommendations to prevent future failures:\n");

        // Most common obstacle
        if (!obstacles.isEmpty()) {
            String mostCommonObstacle = obstacles.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse("Unknown");

            recommendations.append("1. Address the most common obstacle: ").append(mostCommonObstacle).append("\n");
        }

        recommendations.append("2. Break goals into smaller, achievable subtasks\n");
        recommendations.append("3. Schedule regular check-ins for goal progress\n");
        recommendations.append("4. Allocate more resources/time to similar goals\n");

        return recommendations.toString();
    }

    /**
     * Identify cognitive patterns and inefficiencies
     */
    public CognitivePatternAnalysis analyzeCognitivePatterns(String userId) {
        log.info("Analyzing cognitive patterns for user {}", userId);

        long userId_long = Long.parseLong(userId);
        CognitivePatternAnalysis analysis = new CognitivePatternAnalysis();

        // Analyze goal patterns
        List<Goal> allGoals = goalManagementService.getAllGoals(userId_long);

        analysis.setTotalGoals(allGoals.size());
        analysis.setCompletedGoals((int) allGoals.stream()
                .filter(g -> g.getStatus() == Goal.GoalStatus.COMPLETED).count());
        analysis.setFailedGoals((int) allGoals.stream()
                .filter(g -> g.getStatus() == Goal.GoalStatus.FAILED).count());

        // Calculate success rate
        int totalFinished = analysis.getCompletedGoals() + analysis.getFailedGoals();
        if (totalFinished > 0) {
            analysis.setOverallSuccessRate((double) analysis.getCompletedGoals() / totalFinished);
        }

        // Identify preferred goal types (most common objectives)
        Map<String, Integer> objectiveTypes = new HashMap<>();
        for (Goal goal : allGoals) {
            String type = goal.getObjective().split(" ")[0]; // First word
            objectiveTypes.merge(type, 1, Integer::sum);
        }
        analysis.setPreferredGoalTypes(objectiveTypes);

        return analysis;
    }

    /**
     * Result class for goal reflection
     */
    public static class ReflectionResult {
        public Long goalId;
        public String objective;
        public Map<String, Object> executionData;
        public String aiInsights;
        public Map<String, Object> insights;
        public String error;

        // Getters and setters
        public Long getGoalId() { return goalId; }
        public void setGoalId(Long goalId) { this.goalId = goalId; }
        public String getObjective() { return objective; }
        public void setObjective(String objective) { this.objective = objective; }
        public Map<String, Object> getExecutionData() { return executionData; }
        public void setExecutionData(Map<String, Object> executionData) { this.executionData = executionData; }
        public String getAiInsights() { return aiInsights; }
        public void setAiInsights(String aiInsights) { this.aiInsights = aiInsights; }
        public Map<String, Object> getInsights() { return insights; }
        public void setInsights(Map<String, Object> insights) { this.insights = insights; }
        public String getError() { return error; }
        public void setError(String error) { this.error = error; }
    }

    /**
     * Result class for failure analysis
     */
    public static class FailureAnalysis {
        public Integer failureCount;
        public Goal.GoalPriority priority;
        public Map<String, Integer> commonObstacles;
        public String recommendations;

        // Getters and setters
        public Integer getFailureCount() { return failureCount; }
        public void setFailureCount(Integer failureCount) { this.failureCount = failureCount; }
        public Goal.GoalPriority getPriority() { return priority; }
        public void setPriority(Goal.GoalPriority priority) { this.priority = priority; }
        public Map<String, Integer> getCommonObstacles() { return commonObstacles; }
        public void setCommonObstacles(Map<String, Integer> commonObstacles) { this.commonObstacles = commonObstacles; }
        public String getRecommendations() { return recommendations; }
        public void setRecommendations(String recommendations) { this.recommendations = recommendations; }
    }

    /**
     * Result class for cognitive pattern analysis
     */
    public static class CognitivePatternAnalysis {
        public Integer totalGoals;
        public Integer completedGoals;
        public Integer failedGoals;
        public Double overallSuccessRate;
        public Map<String, Integer> preferredGoalTypes;

        // Getters and setters
        public Integer getTotalGoals() { return totalGoals; }
        public void setTotalGoals(Integer totalGoals) { this.totalGoals = totalGoals; }
        public Integer getCompletedGoals() { return completedGoals; }
        public void setCompletedGoals(Integer completedGoals) { this.completedGoals = completedGoals; }
        public Integer getFailedGoals() { return failedGoals; }
        public void setFailedGoals(Integer failedGoals) { this.failedGoals = failedGoals; }
        public Double getOverallSuccessRate() { return overallSuccessRate; }
        public void setOverallSuccessRate(Double overallSuccessRate) { this.overallSuccessRate = overallSuccessRate; }
        public Map<String, Integer> getPreferredGoalTypes() { return preferredGoalTypes; }
        public void setPreferredGoalTypes(Map<String, Integer> preferredGoalTypes) { this.preferredGoalTypes = preferredGoalTypes; }
    }
}




