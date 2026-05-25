package Future.Jarvis.world.model;

import java.time.LocalDateTime;
import java.util.Map;

public record TemporalEvent(
        String eventId,
        LocalDateTime timestamp,
        String eventType,
        String description,
        int priority,
        Map<String, Object> metadata
) {}
