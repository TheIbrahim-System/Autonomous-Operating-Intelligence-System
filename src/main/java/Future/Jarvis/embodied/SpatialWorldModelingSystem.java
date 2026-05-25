package Future.Jarvis.embodied;

import Future.Jarvis.embodied.model.*;
import Future.Jarvis.world.WorldModelEngine;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class SpatialWorldModelingSystem {

    private final WorldModelEngine worldModelEngine;
    private final Map<Long, SpatialMapSnapshot> snapshots = new ConcurrentHashMap<>();
    private static final int MAX_OBJECTS = 120;

    public SpatialWorldModelingSystem(WorldModelEngine worldModelEngine) {
        this.worldModelEngine = worldModelEngine;
    }

    public SpatialMapSnapshot buildSpatialSnapshot(Long userId, UnifiedEmbodiedPerceptionState perceptionState) {
        Map<String, Object> graph = worldModelEngine.getWorldGraph(userId);
        List<SpatialObject> objects = extractGraphObjects(graph);
        List<SpatialObject> perceivedObjects = extractPerceptionObjects(perceptionState);
        List<SpatialObject> merged = mergeObjects(objects, perceivedObjects);

        List<String> zones = merged.stream()
                .map(SpatialObject::zone)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .toList();
        Map<String, Double> occupancy = estimateOccupancy(zones, merged);
        List<String> paths = inferMovementPaths(zones);

        double confidence = clamp((perceptionState.confidence() * 0.65) + 0.25 + Math.min(0.1, merged.size() / 300.0));
        SpatialMapSnapshot snapshot = new SpatialMapSnapshot(
                "spatial-" + userId + "-" + System.nanoTime(),
                merged,
                zones,
                occupancy,
                paths,
                confidence,
                LocalDateTime.now()
        );
        snapshots.put(userId, snapshot);
        return snapshot;
    }

    public SpatialMapSnapshot latest(Long userId) {
        return snapshots.get(userId);
    }

    public Map<String, Object> diagnostics(Long userId) {
        SpatialMapSnapshot snapshot = snapshots.get(userId);
        if (snapshot == null) {
            return Map.of("available", false);
        }
        return Map.of(
                "available", true,
                "objectCount", snapshot.objects().size(),
                "zoneCount", snapshot.zones().size(),
                "confidence", snapshot.confidence()
        );
    }

    private List<SpatialObject> extractGraphObjects(Map<String, Object> graph) {
        Object entitiesObj = graph.get("entities");
        if (!(entitiesObj instanceof Collection<?> entities)) {
            return List.of();
        }
        List<SpatialObject> objects = new ArrayList<>();
        for (Object item : entities) {
            if (!(item instanceof Map<?, ?> entity)) {
                continue;
            }
            String entityId = entity.containsKey("entityId")
                    ? String.valueOf(entity.get("entityId"))
                    : "unknown";
            String label = entity.containsKey("name")
                    ? String.valueOf(entity.get("name"))
                    : entityId;
            String zone = zoneFromHash(entityId);
            SpatialPose pose = poseFromHash(entityId);
            objects.add(new SpatialObject(
                    "graph-" + entityId,
                    label,
                    zone,
                    pose,
                    isMovableLabel(label),
                    0.72,
                    Map.of("source", "world_graph"),
                    LocalDateTime.now()
            ));
            if (objects.size() >= MAX_OBJECTS) {
                break;
            }
        }
        return objects;
    }

    private List<SpatialObject> extractPerceptionObjects(UnifiedEmbodiedPerceptionState perceptionState) {
        List<SpatialObject> objects = new ArrayList<>();
        for (SensorReading reading : perceptionState.readings()) {
            Object objectName = reading.reading().get("object");
            if (objectName == null) {
                continue;
            }
            String objectId = "sensor-" + reading.sensorId() + "-" + objectName;
            String label = String.valueOf(objectName);
            String zone = String.valueOf(reading.reading().getOrDefault("zone", zoneFromHash(objectId)));
            double x = asDouble(reading.reading().getOrDefault("x", poseFromHash(objectId).x()));
            double y = asDouble(reading.reading().getOrDefault("y", poseFromHash(objectId).y()));
            double z = asDouble(reading.reading().getOrDefault("z", 0.0));

            objects.add(new SpatialObject(
                    objectId,
                    label,
                    zone,
                    new SpatialPose(x, y, z, 0.0, 0.0, 0.0),
                    isMovableLabel(label),
                    clamp(reading.confidence()),
                    Map.of("source", "sensor_fusion", "sensorType", reading.sensorType()),
                    reading.capturedAt()
            ));
            if (objects.size() >= MAX_OBJECTS) {
                break;
            }
        }
        return objects;
    }

    private List<SpatialObject> mergeObjects(List<SpatialObject> graphObjects, List<SpatialObject> perceivedObjects) {
        Map<String, SpatialObject> byLabel = new LinkedHashMap<>();
        for (SpatialObject object : graphObjects) {
            byLabel.put(object.label().toLowerCase(Locale.ROOT), object);
        }
        for (SpatialObject perceived : perceivedObjects) {
            byLabel.put(perceived.label().toLowerCase(Locale.ROOT), perceived);
        }
        return byLabel.values().stream().limit(MAX_OBJECTS).toList();
    }

    private Map<String, Double> estimateOccupancy(List<String> zones, List<SpatialObject> objects) {
        Map<String, Double> occupancy = new HashMap<>();
        if (zones.isEmpty()) {
            return occupancy;
        }
        for (String zone : zones) {
            long count = objects.stream().filter(o -> zone.equals(o.zone())).count();
            occupancy.put(zone, clamp(count / 20.0));
        }
        return occupancy;
    }

    private List<String> inferMovementPaths(List<String> zones) {
        if (zones.size() <= 1) {
            return zones;
        }
        List<String> paths = new ArrayList<>();
        for (int i = 0; i < zones.size() - 1; i++) {
            paths.add(zones.get(i) + "->" + zones.get(i + 1));
        }
        return paths;
    }

    private SpatialPose poseFromHash(String key) {
        int hash = Math.abs(Objects.requireNonNullElse(key, "default").hashCode());
        double x = (hash % 1000) / 100.0;
        double y = ((hash / 1000) % 1000) / 100.0;
        return new SpatialPose(x, y, 0.0, 0.0, 0.0, 0.0);
    }

    private String zoneFromHash(String key) {
        String[] zones = {"zone_a", "zone_b", "zone_c", "zone_d"};
        int hash = Math.abs(Objects.requireNonNullElse(key, "default").hashCode());
        return zones[hash % zones.length];
    }

    private boolean isMovableLabel(String label) {
        String lower = label.toLowerCase(Locale.ROOT);
        return lower.contains("book") || lower.contains("notebook") || lower.contains("box")
                || lower.contains("object") || lower.contains("tool");
    }

    private double asDouble(Object value) {
        return value instanceof Number n ? n.doubleValue() : 0.0;
    }

    private double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
