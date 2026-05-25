package Future.Jarvis.embodied;

import Future.Jarvis.embodied.model.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class PhysicalSafetyGovernanceService {

    @Value("${jarvis.embodied.safety.max-collision-probability:0.45}")
    private double maxCollisionProbability;

    @Value("${jarvis.embodied.safety.max-failure-probability:0.55}")
    private double maxFailureProbability;

    @Value("${jarvis.embodied.safety.max-velocity:1.0}")
    private double maxVelocity;

    @Value("${jarvis.embodied.safety.require-human-for-risky:true}")
    private boolean requireHumanForRisky;

    public SafetyValidationResult validate(EmbodiedCommand command,
                                           MotorPlan plan,
                                           PhysicalSimulationResult simulation,
                                           UnifiedEmbodiedPerceptionState perceptionState) {
        List<String> violations = new ArrayList<>();
        List<String> mitigations = new ArrayList<>();

        if (!simulation.feasible()) {
            violations.add("Simulation marked plan as infeasible");
        }
        if (simulation.collisionProbability() > maxCollisionProbability) {
            violations.add("Collision probability exceeded threshold");
            mitigations.add("Re-plan with reduced velocity and wider clearance");
        }
        if (simulation.failureProbability() > maxFailureProbability) {
            violations.add("Failure probability exceeded threshold");
            mitigations.add("Split task into staged checkpoints");
        }
        if (plan.steps().stream().anyMatch(step -> step.maxVelocity() > maxVelocity)) {
            violations.add("Step velocity exceeded hard safety limit");
            mitigations.add("Clamp max velocity at policy limit");
        }
        if (!perceptionState.anomalies().isEmpty() && perceptionState.confidence() < 0.5) {
            violations.add("Perception confidence insufficient under anomaly conditions");
            mitigations.add("Refresh sensor fusion and require manual confirmation");
        }

        boolean risky = simulation.collisionProbability() > (maxCollisionProbability * 0.8)
                || simulation.failureProbability() > (maxFailureProbability * 0.8);
        boolean requiresHuman = command.requiresHumanConfirmation()
                || (requireHumanForRisky && risky)
                || !perceptionState.anomalies().isEmpty();

        boolean approved = violations.isEmpty();
        if (requiresHuman && approved && risky) {
            approved = false;
            violations.add("Human confirmation required for elevated risk profile");
            mitigations.add("Request explicit operator approval");
        }

        double confidence = clamp(0.9
                - (violations.size() * 0.15)
                - Math.min(0.2, perceptionState.anomalies().size() * 0.05));

        return new SafetyValidationResult(
                approved,
                requiresHuman,
                violations,
                mitigations,
                confidence,
                LocalDateTime.now()
        );
    }

    private double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
