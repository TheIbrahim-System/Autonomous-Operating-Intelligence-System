package Future.Jarvis.metacognition.model;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record MetaCognitiveSnapshot(
        Long userId,
        String trigger,
        CognitiveQualityScorecard qualityScorecard,
        CognitiveHealthStatus healthStatus,
        PredictionValidationResult predictionValidation,
        ReasoningMode reasoningMode,
        OrchestrationRecommendation orchestrationRecommendation,
        OptimizationResult optimizationResult,
        FailureRecoveryPlan recoveryPlan,
        Map<String, String> explainability,
        LocalDateTime generatedAt
) {
    public boolean isSafe() {
        return !healthStatus.runawayRisk()
                && !healthStatus.reflectionLoopRisk()
                && qualityScorecard.overallConfidence() >= 0.35;
    }
}
