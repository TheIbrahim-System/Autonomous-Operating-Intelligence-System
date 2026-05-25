package Future.Jarvis.embodied.model;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record SpatialMapSnapshot(
        String mapId,
        List<SpatialObject> objects,
        List<String> zones,
        Map<String, Double> occupancyByZone,
        List<String> movementPaths,
        double confidence,
        LocalDateTime capturedAt
) {}
