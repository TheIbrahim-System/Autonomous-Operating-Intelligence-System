package Future.Jarvis.metacognition;

import Future.Jarvis.ai.FeedbackLoopSystem;
import Future.Jarvis.metacognition.model.CognitiveHealthStatus;
import Future.Jarvis.metacognition.model.CognitiveQualityScorecard;
import Future.Jarvis.metacognition.model.PredictionValidationResult;
import Future.Jarvis.world.WorldModelEngine;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CognitiveQualityScoringService {

    private final FeedbackLoopSystem feedbackLoopSystem;
    private final WorldModelEngine worldModelEngine;

    public CognitiveQualityScorecard score(Long userId,
                                           CognitiveHealthStatus healthStatus,
                                           PredictionValidationResult predictionValidation) {
        var worldSnapshot = worldModelEngine.getCurrentSnapshot(userId);
        Map<String, Object> state = worldSnapshot.getWorldState();
        FeedbackLoopSystem.AiPerformanceMetrics performance =
                feedbackLoopSystem.analyzePerformance(String.valueOf(userId));

        double executionSuccess = clamp(performance.getSuccessRate() > 0 ? performance.getSuccessRate() : 0.6);
        double reasoningQuality = clamp(0.75 - (healthStatus.cognitiveWorkload() * 0.25) + (executionSuccess * 0.2));
        double memoryRetrievalQuality = clamp(0.7 - (healthStatus.memoryPressure() * 0.2) + (executionSuccess * 0.15));
        double planningEfficiency = clamp(0.75 - (healthStatus.planningRecursionDepth() / 15.0)
                - (toInt(state.get("stalledGoalsCount")) / 30.0));
        double predictionReliability = clamp((predictionValidation.accuracy() * 0.7)
                + ((1.0 - predictionValidation.calibrationGap()) * 0.3));
        double perceptionConfidence = clamp(0.8 - (healthStatus.perceptionLatencyRisk() * 0.35));
        double collaborationQuality = clamp(0.75 - (healthStatus.eventQueuePressure() * 0.25)
                + (0.1 * (toInt(state.get("activeGoalsCount")) > 0 ? 1 : 0)));

        double overall = clamp(weightedAverage(
                reasoningQuality, memoryRetrievalQuality, planningEfficiency, executionSuccess,
                predictionReliability, perceptionConfidence, collaborationQuality
        ));
        double uncertainty = clamp((1.0 - overall) * 0.7 + (predictionValidation.calibrationGap() * 0.3));
        String trend = deriveTrend(overall, predictionValidation.trend(), executionSuccess);

        return new CognitiveQualityScorecard(
                reasoningQuality,
                memoryRetrievalQuality,
                planningEfficiency,
                executionSuccess,
                predictionReliability,
                perceptionConfidence,
                collaborationQuality,
                overall,
                uncertainty,
                trend,
                LocalDateTime.now()
        );
    }

    private double weightedAverage(double reasoning, double memory, double planning, double execution,
                                   double prediction, double perception, double collaboration) {
        return (reasoning * 0.2)
                + (memory * 0.14)
                + (planning * 0.16)
                + (execution * 0.16)
                + (prediction * 0.14)
                + (perception * 0.1)
                + (collaboration * 0.1);
    }

    private String deriveTrend(double overall, String predictionTrend, double executionSuccess) {
        if (overall >= 0.78 && executionSuccess >= 0.75 && !"DEGRADING".equals(predictionTrend)) {
            return "IMPROVING";
        }
        if (overall < 0.55 || "DEGRADING".equals(predictionTrend)) {
            return "DEGRADING";
        }
        return "STABLE";
    }

    private double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    private int toInt(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        return 0;
    }
}
