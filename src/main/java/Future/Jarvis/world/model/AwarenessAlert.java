package Future.Jarvis.world.model;

import java.time.LocalDateTime;
import java.util.Map;

public record AwarenessAlert(
        String alertId,
        String alertType,
        String severity,
        String message,
        LocalDateTime createdAt,
        Map<String, Object> details
) {}
