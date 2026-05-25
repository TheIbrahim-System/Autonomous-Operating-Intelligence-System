package Future.Jarvis.embodied;

import Future.Jarvis.embodied.model.*;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class MotorPlanningSystem {

    private static final int MAX_PLAN_STEPS = 12;

    public MotorPlan buildPlan(EmbodiedCommand command,
                               SpatialMapSnapshot map,
                               UnifiedEmbodiedPerceptionState perceptionState) {
        String targetObject = command.targetObject() == null ? "target_object" : command.targetObject();
        SpatialObject object = locateTargetObject(targetObject, map);
        SpatialPose targetPose = object != null ? object.pose() : new SpatialPose(0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
        String deviceType = command.requiredDeviceType() == null || command.requiredDeviceType().isBlank()
                ? "robotic_arm"
                : command.requiredDeviceType();
        double velocity = boundedVelocity(command.maxVelocity());

        List<MotorPlanStep> steps = new ArrayList<>();
        steps.add(new MotorPlanStep(
                "step-1",
                "navigate_to_target_zone",
                "mobile_base",
                targetPose,
                Math.min(velocity, 0.9),
                0.22,
                Map.of("zone", command.targetZone() == null ? object != null ? object.zone() : "zone_a" : command.targetZone())
        ));
        steps.add(new MotorPlanStep(
                "step-2",
                "align_for_grasp",
                deviceType,
                targetPose,
                Math.min(velocity, 0.5),
                0.28,
                Map.of("targetObject", targetObject)
        ));
        steps.add(new MotorPlanStep(
                "step-3",
                "grasp_object",
                "gripper",
                targetPose,
                Math.min(velocity, 0.4),
                0.31,
                Map.of("targetObject", targetObject, "verifyGrip", true)
        ));
        steps.add(new MotorPlanStep(
                "step-4",
                "deliver_to_zone",
                "mobile_base",
                targetPose,
                Math.min(velocity, 0.8),
                0.26,
                Map.of("destinationZone", command.targetZone() == null ? "zone_b" : command.targetZone())
        ));

        if (perceptionState.anomalies().size() > 1) {
            steps.add(new MotorPlanStep(
                    "step-5",
                    "reconfirm_environment",
                    "camera",
                    targetPose,
                    0.2,
                    0.15,
                    Map.of("reason", "perception_anomaly_guard")
            ));
        }

        if (steps.size() > MAX_PLAN_STEPS) {
            steps = steps.subList(0, MAX_PLAN_STEPS);
        }

        double collisionRisk = estimateCollisionRisk(map, perceptionState, steps);
        double energyEstimate = Math.max(0.1, steps.size() * 0.15 + collisionRisk * 0.5);
        double confidence = clamp(0.75 - (collisionRisk * 0.4) - Math.min(0.2, perceptionState.anomalies().size() * 0.04)
                + (map.confidence() * 0.2));

        return new MotorPlan(
                "plan-" + command.commandId(),
                command.objective(),
                List.copyOf(steps),
                collisionRisk,
                energyEstimate,
                confidence,
                LocalDateTime.now()
        );
    }

    private SpatialObject locateTargetObject(String targetObject, SpatialMapSnapshot map) {
        return map.objects().stream()
                .filter(object -> object.label().equalsIgnoreCase(targetObject)
                        || object.objectId().toLowerCase(Locale.ROOT).contains(targetObject.toLowerCase(Locale.ROOT)))
                .findFirst()
                .orElseGet(() -> map.objects().stream().findFirst().orElse(null));
    }

    private double estimateCollisionRisk(SpatialMapSnapshot map,
                                         UnifiedEmbodiedPerceptionState perceptionState,
                                         List<MotorPlanStep> steps) {
        double occupancyRisk = map.occupancyByZone().values().stream().mapToDouble(v -> v).average().orElse(0.2);
        double anomalyRisk = Math.min(0.3, perceptionState.anomalies().size() * 0.05);
        double complexityRisk = Math.min(0.2, steps.size() * 0.02);
        return clamp(0.12 + occupancyRisk * 0.5 + anomalyRisk + complexityRisk);
    }

    private double boundedVelocity(double velocity) {
        if (velocity <= 0.0) {
            return 0.6;
        }
        return Math.max(0.1, Math.min(1.2, velocity));
    }

    private double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
