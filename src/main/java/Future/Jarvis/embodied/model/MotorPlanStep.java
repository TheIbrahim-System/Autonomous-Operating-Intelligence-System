package Future.Jarvis.embodied.model;

import java.util.Map;

public record MotorPlanStep(
        String stepId,
        String action,
        String deviceType,
        SpatialPose targetPose,
        double maxVelocity,
        double riskScore,
        Map<String, Object> metadata
) {}
