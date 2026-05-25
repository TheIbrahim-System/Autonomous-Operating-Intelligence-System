package Future.Jarvis.metacognition;

import Future.Jarvis.metacognition.model.CognitiveHealthStatus;
import Future.Jarvis.metacognition.model.CognitiveQualityScorecard;
import Future.Jarvis.metacognition.model.ReasoningMode;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DynamicReasoningStrategyServiceTest {

    private final DynamicReasoningStrategyService service = new DynamicReasoningStrategyService();

    @Test
    void selectsSafetyEscalatedWhenRunawayRiskDetected() {
        var score = score(0.8, 0.2);
        var health = health(0.95, 0.8, true, false);

        assertEquals(ReasoningMode.SAFETY_ESCALATED, service.choose(score, health));
    }

    @Test
    void selectsDeepReflectiveWhenUncertaintyHigh() {
        var score = score(0.4, 0.72);
        var health = health(0.5, 0.3, false, false);

        assertEquals(ReasoningMode.DEEP_REFLECTIVE, service.choose(score, health));
    }

    @Test
    void selectsFastWhenConfidenceHighAndLoadLow() {
        var score = score(0.82, 0.2);
        var health = health(0.4, 0.2, false, false);

        assertEquals(ReasoningMode.FAST, service.choose(score, health));
    }

    private CognitiveQualityScorecard score(double confidence, double uncertainty) {
        return new CognitiveQualityScorecard(
                confidence, confidence, confidence, confidence, confidence, confidence, confidence,
                confidence, uncertainty, "STABLE", LocalDateTime.now()
        );
    }

    private CognitiveHealthStatus health(double workload, double queue, boolean runaway, boolean reflectionLoopRisk) {
        return new CognitiveHealthStatus(
                workload, queue, 0.5, 0.5, 0.5, 0.4, 3,
                runaway, reflectionLoopRisk, Map.of(), LocalDateTime.now()
        );
    }
}
