package Future.Jarvis.metacognition.model;

import java.time.LocalDateTime;

public record OptimizationAction(
        String actionId,
        String actionType,
        String target,
        String previousValue,
        String newValue,
        String rationale,
        boolean reversible,
        boolean bounded,
        String status,
        LocalDateTime createdAt
) {}
