package Future.Jarvis.ai;

import Future.Jarvis.memory.CognitiveMemoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Feedback Loop System - Implements learning-like behavior by analyzing
 * AI performance, storing insights, and adjusting future prompts dynamically.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FeedbackLoopSystem {

    private final CognitiveMemoryService cognitiveMemoryService;
    private final AiRouterService aiRouterService;

    /**
     * Records a feedback loop entry after AI interaction.
     */
    public void recordFeedback(String userId, String userInput, StructuredAiResponse aiResponse,
                              String actualOutcome, boolean wasSuccessful) {
        log.debug("Recording feedback for user {}: success={}", userId, wasSuccessful);

        // Store the interaction pattern
        cognitiveMemoryService.storeShortTerm(userId,
            "AI Interaction: " + userInput + " -> " + aiResponse.action(),
            Map.of(
                "input", userInput,
                "aiAction", aiResponse.action(),
                "outcome", actualOutcome,
                "success", wasSuccessful
            ));

        // Store learning insights
        if (wasSuccessful) {
            storePositiveLearning(userId, userInput, aiResponse, actualOutcome);
        } else {
            storeNegativeLearning(userId, userInput, aiResponse, actualOutcome);
        }

        // Update AI prompt adjustments
        updatePromptAdjustments(userId, aiResponse, wasSuccessful);
    }

    /**
     * Stores positive learning patterns.
     */
    private void storePositiveLearning(String userId, String userInput, StructuredAiResponse aiResponse, String outcome) {
        String learning = String.format("SUCCESS: Input '%s' correctly mapped to action '%s'",
            userInput, aiResponse.action());

        cognitiveMemoryService.storeLongTerm(userId, learning,
            Map.of(
                "type", "positive_learning",
                "input_pattern", extractPattern(userInput),
                "action", aiResponse.action(),
                "confidence", 0.9
            ));

        log.debug("Stored positive learning for user {}: {}", userId, aiResponse.action());
    }

    /**
     * Stores negative learning patterns to avoid future mistakes.
     */
    private void storeNegativeLearning(String userId, String userInput, StructuredAiResponse aiResponse, String outcome) {
        String learning = String.format("CORRECTION: Input '%s' should not map to '%s' because: %s",
            userInput, aiResponse.action(), outcome);

        cognitiveMemoryService.storeLongTerm(userId, learning,
            Map.of(
                "type", "negative_learning",
                "input_pattern", extractPattern(userInput),
                "incorrect_action", aiResponse.action(),
                "correction_reason", outcome,
                "confidence", 0.7
            ));

        log.debug("Stored negative learning for user {}: {}", userId, aiResponse.action());
    }

    /**
     * Updates AI prompt adjustments based on feedback.
     */
    private void updatePromptAdjustments(String userId, StructuredAiResponse aiResponse, boolean wasSuccessful) {
        if (!wasSuccessful) {
            // Store adjustment for future prompts
            String adjustment = String.format("Avoid action '%s' for similar inputs", aiResponse.action());

            cognitiveMemoryService.storeSemantic(userId, adjustment,
                Map.of(
                    "type", "prompt_adjustment",
                    "action", aiResponse.action(),
                    "reason", "previous_failure"
                ));
        }
    }

    /**
     * Gets learning insights for prompt enhancement.
     */
    public String getLearningInsights(String userId, String currentInput) {
        // Retrieve relevant learning from memory
        var relevantMemories = cognitiveMemoryService.retrieveRelevantMemories(userId, currentInput, 3);

        StringBuilder insights = new StringBuilder();
        insights.append("LEARNING INSIGHTS:\n");

        for (var memory : relevantMemories) {
            if ("positive_learning".equals(memory.getMetadata().get("type")) ||
                "negative_learning".equals(memory.getMetadata().get("type"))) {
                insights.append("- ").append(memory.getContent()).append("\n");
            }
        }

        return insights.toString();
    }

    /**
     * Analyzes success patterns to improve AI routing.
     */
    public AiPerformanceMetrics analyzePerformance(String userId) {
        var allMemories = cognitiveMemoryService.retrieveRelevantMemories(userId, "", 100);

        int totalInteractions = 0;
        int successfulInteractions = 0;
        int taskCreations = 0;
        int taskQueries = 0;

        for (var memory : allMemories) {
            Map<String, Object> metadata = memory.getMetadata();

            if (metadata.containsKey("success")) {
                totalInteractions++;
                if (Boolean.TRUE.equals(metadata.get("success"))) {
                    successfulInteractions++;
                }
            }

            String action = (String) metadata.get("aiAction");
            if ("CREATE_TASK".equals(action)) {
                taskCreations++;
            } else if ("SHOW_TASKS".equals(action)) {
                taskQueries++;
            }
        }

        double successRate = totalInteractions > 0 ? (double) successfulInteractions / totalInteractions : 0.0;

        return new AiPerformanceMetrics(successRate, totalInteractions, taskCreations, taskQueries);
    }

    /**
     * Extracts pattern from input for learning.
     */
    private String extractPattern(String input) {
        // Simple pattern extraction - convert to lowercase and remove punctuation
        return input.toLowerCase()
                .replaceAll("[^a-zA-Z0-9\\s]", "")
                .trim();
    }

    /**
     * Performance metrics for monitoring AI effectiveness.
     */
    public static class AiPerformanceMetrics {
        private final double successRate;
        private final int totalInteractions;
        private final int taskCreations;
        private final int taskQueries;

        public AiPerformanceMetrics(double successRate, int totalInteractions, int taskCreations, int taskQueries) {
            this.successRate = successRate;
            this.totalInteractions = totalInteractions;
            this.taskCreations = taskCreations;
            this.taskQueries = taskQueries;
        }

        public double getSuccessRate() { return successRate; }
        public int getTotalInteractions() { return totalInteractions; }
        public int getTaskCreations() { return taskCreations; }
        public int getTaskQueries() { return taskQueries; }

        @Override
        public String toString() {
            return String.format("AI Performance: %.2f%% success (%d/%d), Tasks: %d created, %d queried",
                successRate * 100, (int)(successRate * totalInteractions), totalInteractions,
                taskCreations, taskQueries);
        }
    }
}
