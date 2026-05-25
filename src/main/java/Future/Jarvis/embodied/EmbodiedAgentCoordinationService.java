package Future.Jarvis.embodied;

import Future.Jarvis.embodied.model.MotorPlan;
import Future.Jarvis.embodied.model.PhysicalSimulationResult;
import Future.Jarvis.embodied.model.UnifiedEmbodiedPerceptionState;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class EmbodiedAgentCoordinationService {

    public Map<String, Object> coordinate(MotorPlan plan,
                                          PhysicalSimulationResult simulation,
                                          UnifiedEmbodiedPerceptionState perceptionState) {
        List<String> activeAgents = new ArrayList<>();
        activeAgents.add("NAVIGATION_AGENT");
        activeAgents.add("MANIPULATION_AGENT");
        activeAgents.add("SENSOR_AGENT");
        activeAgents.add("SAFETY_AGENT");

        String strategy = simulation.collisionProbability() > 0.4 || !perceptionState.anomalies().isEmpty()
                ? "SAFETY_DOMINANT"
                : "BALANCED_PARALLEL";
        int parallelism = "SAFETY_DOMINANT".equals(strategy) ? 1 : 2;

        return Map.of(
                "strategy", strategy,
                "parallelism", parallelism,
                "activeAgents", activeAgents,
                "stepCount", plan.steps().size(),
                "generatedAt", LocalDateTime.now()
        );
    }
}
