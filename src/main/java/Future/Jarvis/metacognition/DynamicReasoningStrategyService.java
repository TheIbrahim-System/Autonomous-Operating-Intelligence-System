package Future.Jarvis.metacognition;

import Future.Jarvis.metacognition.model.CognitiveHealthStatus;
import Future.Jarvis.metacognition.model.CognitiveQualityScorecard;
import Future.Jarvis.metacognition.model.ReasoningMode;
import org.springframework.stereotype.Service;

@Service
public class DynamicReasoningStrategyService {

    public ReasoningMode choose(CognitiveQualityScorecard scorecard, CognitiveHealthStatus healthStatus) {
        if (healthStatus.runawayRisk() || healthStatus.reflectionLoopRisk()) {
            return ReasoningMode.SAFETY_ESCALATED;
        }

        if (scorecard.uncertaintyEstimate() > 0.65 || scorecard.overallConfidence() < 0.45) {
            return ReasoningMode.DEEP_REFLECTIVE;
        }

        if (scorecard.overallConfidence() > 0.72
                && healthStatus.cognitiveWorkload() < 0.6
                && healthStatus.eventQueuePressure() < 0.5) {
            return ReasoningMode.FAST;
        }

        return ReasoningMode.BALANCED;
    }
}
