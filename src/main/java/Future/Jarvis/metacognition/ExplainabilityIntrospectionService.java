package Future.Jarvis.metacognition;

import Future.Jarvis.metacognition.model.*;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class ExplainabilityIntrospectionService {

    public Map<String, String> explain(CognitiveQualityScorecard scorecard,
                                       CognitiveHealthStatus healthStatus,
                                       ReasoningMode mode,
                                       OptimizationResult optimizationResult,
                                       FailureRecoveryPlan recoveryPlan,
                                       PredictionValidationResult predictionValidation) {
        Map<String, String> explanation = new LinkedHashMap<>();
        explanation.put("reasoningMode", explainReasoningMode(mode, scorecard, healthStatus));
        explanation.put("confidenceShift", explainConfidence(scorecard, predictionValidation));
        explanation.put("optimization", explainOptimization(optimizationResult));
        explanation.put("recovery", explainRecovery(recoveryPlan));
        return explanation;
    }

    private String explainReasoningMode(ReasoningMode mode,
                                        CognitiveQualityScorecard scorecard,
                                        CognitiveHealthStatus healthStatus) {
        return "Mode=" + mode +
                ", uncertainty=" + String.format("%.2f", scorecard.uncertaintyEstimate()) +
                ", workload=" + String.format("%.2f", healthStatus.cognitiveWorkload()) +
                ", queuePressure=" + String.format("%.2f", healthStatus.eventQueuePressure());
    }

    private String explainConfidence(CognitiveQualityScorecard scorecard,
                                     PredictionValidationResult predictionValidation) {
        return "OverallConfidence=" + String.format("%.2f", scorecard.overallConfidence()) +
                ", uncertainty=" + String.format("%.2f", scorecard.uncertaintyEstimate()) +
                ", predictionAccuracy=" + String.format("%.2f", predictionValidation.accuracy()) +
                ", calibrationGap=" + String.format("%.2f", predictionValidation.calibrationGap());
    }

    private String explainOptimization(OptimizationResult result) {
        if (!result.optimized()) {
            return result.summary();
        }
        return "Applied " + result.actions().size() + " reversible bounded actions: "
                + result.actions().stream().map(OptimizationAction::target).toList();
    }

    private String explainRecovery(FailureRecoveryPlan recoveryPlan) {
        if (!recoveryPlan.recoveryRequired()) {
            return "No recovery required.";
        }
        return "RecoveryType=" + recoveryPlan.dominantFailureType() +
                ", actions=" + recoveryPlan.actions().stream().map(RecoveryAction::actionType).toList();
    }
}
