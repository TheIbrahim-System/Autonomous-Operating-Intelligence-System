package Future.Jarvis.embodied.model;

import java.time.LocalDateTime;
import java.util.Map;

public record EmbodiedCommand(
        String commandId,
        Long userId,
        String objective,
        String targetObject,
        String targetZone,
        String requiredDeviceType,
        double maxVelocity,
        boolean requiresHumanConfirmation,
        Map<String, Object> context,
        LocalDateTime createdAt
) {}
