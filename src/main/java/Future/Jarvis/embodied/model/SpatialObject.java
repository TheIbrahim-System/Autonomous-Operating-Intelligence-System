package Future.Jarvis.embodied.model;

import java.time.LocalDateTime;
import java.util.Map;

public record SpatialObject(
        String objectId,
        String label,
        String zone,
        SpatialPose pose,
        boolean movable,
        double confidence,
        Map<String, Object> metadata,
        LocalDateTime lastSeenAt
) {}
