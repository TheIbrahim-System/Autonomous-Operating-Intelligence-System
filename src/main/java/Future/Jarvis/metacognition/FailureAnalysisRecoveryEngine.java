package Future.Jarvis.metacognition;

import Future.Jarvis.metacognition.model.*;
import Future.Jarvis.world.model.WorldValidationReport;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class FailureAnalysisRecoveryEngine {

    public FailureRecoveryPlan analyze(CognitiveQualityScorecard scorecard,
                                       CognitiveHealthStatus healthStatus,
                                       PredictionValidationResult predictionValidation,
                                       WorldValidationReport worldValidation) {
        List<RecoveryAction> actions = new ArrayList<>();
        String dominantFailure = "NONE";

        if (!worldValidation.accepted()) {
            dominantFailure = "WORLD_STATE_CONTRADICTION";
            actions.add(new RecoveryAction(
                    "ROLLBACK_WORLD_UPDATE",
                    "HIGH",
                    "World state validation failed; isolate contradictory graph updates.",
                    true
            ));
            actions.add(new RecoveryAction(
                    "CONFIDENCE_REDUCTION",
                    "MEDIUM",
                    "Reduce reasoning and execution confidence until graph consistency is restored.",
                    false
            ));
        }

        if (scorecard.uncertaintyEstimate() > 0.7 || predictionValidation.calibrationGap() > 0.6) {
            if ("NONE".equals(dominantFailure)) {
                dominantFailure = "PREDICTION_INSTABILITY";
            }
            actions.add(new RecoveryAction(
                    "FALLBACK_REASONING_MODE",
                    "HIGH",
                    "Switch to reflection-heavy reasoning and require additional evidence.",
                    false
            ));
            actions.add(new RecoveryAction(
                    "HUMAN_CONFIRMATION_ESCALATION",
                    "HIGH",
                    "Escalate decisions above risk threshold for user confirmation.",
                    true
            ));
        }

        if (healthStatus.runawayRisk() || healthStatus.reflectionLoopRisk()) {
            if ("NONE".equals(dominantFailure)) {
                dominantFailure = "RUNAWAY_COGNITION_RISK";
            }
            actions.add(new RecoveryAction(
                    "PAUSE_AUTONOMY",
                    "CRITICAL",
                    "Suspend autonomous execution and reduce scheduling frequency.",
                    true
            ));
            actions.add(new RecoveryAction(
                    "REPLAN_WITH_BOUNDS",
                    "HIGH",
                    "Rebuild plan with reduced depth and constrained recursion.",
                    false
            ));
        }

        if (scorecard.memoryRetrievalQuality() < 0.45) {
            if ("NONE".equals(dominantFailure)) {
                dominantFailure = "MEMORY_QUALITY_DEGRADATION";
            }
            actions.add(new RecoveryAction(
                    "MEMORY_RETRIEVAL_REBALANCE",
                    "MEDIUM",
                    "Increase retrieval diversity and clean stale memory entries.",
                    false
            ));
        }

        boolean required = !actions.isEmpty();
        String rationale = required
                ? "Recovery plan generated due to detected cognitive risks and quality degradations."
                : "No recovery action required; system remains within safe quality bounds.";

        return new FailureRecoveryPlan(required, dominantFailure, actions, rationale, LocalDateTime.now());
    }
}
