package Future.Jarvis.embodied;

import Future.Jarvis.embodied.model.MotorPlan;
import Future.Jarvis.embodied.model.MotorPlanStep;
import Future.Jarvis.embodied.model.PhysicalSimulationResult;
import Future.Jarvis.embodied.model.SpatialMapSnapshot;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class PhysicalSimulationValidationEngine {

    public PhysicalSimulationResult simulate(MotorPlan plan, SpatialMapSnapshot map) {
        int steps = plan.steps().size();
        double occupancy = map.occupancyByZone().values().stream().mapToDouble(v -> v).average().orElse(0.2);
        double peakStepRisk = plan.steps().stream().mapToDouble(MotorPlanStep::riskScore).max().orElse(0.2);

        double collisionProbability = clamp((plan.collisionRisk() * 0.55) + (occupancy * 0.35) + (peakStepRisk * 0.2));
        double failureProbability = clamp((1.0 - plan.confidence()) * 0.6 + (collisionProbability * 0.35));
        double energyUsage = Math.max(0.1, plan.energyEstimate() + (occupancy * 0.25));
        long projectedDurationMs = (long) (steps * 1350L + (collisionProbability * 2400));
        boolean feasible = collisionProbability < 0.65 && failureProbability < 0.7;

        List<String> warnings = new ArrayList<>();
        if (collisionProbability > 0.5) {
            warnings.add("Elevated collision probability");
        }
        if (failureProbability > 0.5) {
            warnings.add("Execution failure probability is high");
        }
        if (occupancy > 0.7) {
            warnings.add("High occupancy map may constrain motion");
        }

        List<String> alternatives = List.of(
                "reduce_velocity",
                "split_plan_into_checkpoints",
                "request_human_confirmation"
        );

        Map<String, Object> metrics = new HashMap<>();
        metrics.put("stepCount", steps);
        metrics.put("occupancy", occupancy);
        metrics.put("peakStepRisk", peakStepRisk);

        return new PhysicalSimulationResult(
                "sim-" + plan.planId(),
                feasible,
                collisionProbability,
                failureProbability,
                energyUsage,
                projectedDurationMs,
                warnings,
                alternatives,
                metrics
        );
    }

    private double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
