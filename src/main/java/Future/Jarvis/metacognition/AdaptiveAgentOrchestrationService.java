package Future.Jarvis.metacognition;

import Future.Jarvis.metacognition.model.CognitiveHealthStatus;
import Future.Jarvis.metacognition.model.CognitiveQualityScorecard;
import Future.Jarvis.metacognition.model.OrchestrationRecommendation;
import Future.Jarvis.metacognition.model.ReasoningMode;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AdaptiveAgentOrchestrationService {

    public OrchestrationRecommendation recommend(CognitiveQualityScorecard scorecard,
                                                 CognitiveHealthStatus healthStatus,
                                                 ReasoningMode mode) {
        int parallelism;
        String pattern;
        List<String> preferredRoles;
        String rationale;

        if (mode == ReasoningMode.SAFETY_ESCALATED) {
            parallelism = 1;
            pattern = "SEQUENTIAL_SAFE";
            preferredRoles = List.of("PLANNER", "REFLECTION", "MEMORY");
            rationale = "Safety escalation active; avoid swarm behavior and prioritize deterministic reasoning.";
        } else if (mode == ReasoningMode.DEEP_REFLECTIVE) {
            parallelism = 2;
            pattern = "REFLECTION_HEAVY";
            preferredRoles = List.of("PLANNER", "REFLECTION", "RESEARCH", "MEMORY");
            rationale = "High uncertainty requires reflective and evidence-oriented delegation.";
        } else if (scorecard.overallConfidence() > 0.75 && healthStatus.eventQueuePressure() < 0.5) {
            parallelism = 4;
            pattern = "PARALLEL_EXECUTION";
            preferredRoles = List.of("PLANNER", "EXECUTOR", "RESEARCH", "COMMUNICATION");
            rationale = "Healthy confidence and low queue pressure allow wider parallel execution.";
        } else {
            parallelism = 3;
            pattern = "BALANCED_MIX";
            preferredRoles = List.of("PLANNER", "EXECUTOR", "MEMORY");
            rationale = "Default balanced strategy for mixed-load cognition.";
        }

        return new OrchestrationRecommendation(
                parallelism,
                pattern,
                preferredRoles,
                rationale,
                LocalDateTime.now()
        );
    }
}
