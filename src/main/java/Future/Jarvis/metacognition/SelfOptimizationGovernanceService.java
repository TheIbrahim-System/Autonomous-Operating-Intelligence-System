package Future.Jarvis.metacognition;

import Future.Jarvis.metacognition.model.OptimizationAction;
import Future.Jarvis.metacognition.model.OptimizationProfile;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Set;

@Service
public class SelfOptimizationGovernanceService {

    private static final Set<String> FORBIDDEN_TARGETS = Set.of(
            "security", "permissions", "safety_controller", "observability", "auth", "jwt");

    public boolean isAllowed(OptimizationAction action) {
        if (!action.bounded() || !action.reversible()) {
            return false;
        }
        return FORBIDDEN_TARGETS.stream().noneMatch(target -> action.target().toLowerCase().contains(target));
    }

    public boolean withinBounds(OptimizationProfile profile) {
        return profile.getPromptTemperatureBias() >= -0.3 && profile.getPromptTemperatureBias() <= 0.3
                && profile.getMemoryRetrievalLimit() >= 5 && profile.getMemoryRetrievalLimit() <= 50
                && profile.getPlanningDepthLimit() >= 1 && profile.getPlanningDepthLimit() <= 10
                && profile.getDelegationParallelismLimit() >= 1 && profile.getDelegationParallelismLimit() <= 8
                && profile.getPredictionConfidenceBias() >= -0.25 && profile.getPredictionConfidenceBias() <= 0.25
                && profile.getEventPriorityBias() >= -0.25 && profile.getEventPriorityBias() <= 0.25;
    }

    public Map<String, Object> governanceReport(OptimizationAction action, OptimizationProfile profile) {
        return Map.of(
                "actionAllowed", isAllowed(action),
                "profileWithinBounds", withinBounds(profile),
                "reversible", action.reversible(),
                "bounded", action.bounded()
        );
    }
}
