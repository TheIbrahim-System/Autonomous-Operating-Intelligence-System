package Future.Jarvis.embodied.model;

import java.time.LocalDateTime;
import java.util.List;

public record MotorPlan(
        String planId,
        String objective,
        List<MotorPlanStep> steps,
        double collisionRisk,
        double energyEstimate,
        double confidence,
        LocalDateTime createdAt
) {}
