package Future.Jarvis.world.graph;

import Future.Jarvis.world.model.WorldEntity;
import Future.Jarvis.world.model.WorldEntityType;
import Future.Jarvis.world.model.WorldRelationship;
import Future.Jarvis.world.model.WorldRelationshipType;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class UnifiedCognitiveWorldGraph {

    private final Map<String, WorldEntity> entities = new ConcurrentHashMap<>();
    private final Map<String, WorldRelationship> relationships = new ConcurrentHashMap<>();

    public WorldEntity upsertEntity(String entityId,
                                    WorldEntityType type,
                                    String label,
                                    Map<String, Object> attributes,
                                    double confidence) {
        return entities.compute(entityId, (id, existing) -> {
            if (existing == null) {
                return new WorldEntity(entityId, type, label, attributes, confidence);
            }
            existing.setLabel(label);
            existing.mergeAttributes(attributes);
            existing.setConfidence(Math.max(existing.getConfidence(), confidence));
            return existing;
        });
    }

    public void upsertRelationship(String sourceEntityId,
                                   String targetEntityId,
                                   WorldRelationshipType relationshipType,
                                   double weight,
                                   Map<String, Object> metadata) {
        WorldRelationship relationship = new WorldRelationship(
                sourceEntityId,
                targetEntityId,
                relationshipType,
                weight,
                metadata
        );
        relationships.put(relationship.key(), relationship);
    }

    public Optional<WorldEntity> findEntity(String entityId) {
        return Optional.ofNullable(entities.get(entityId));
    }

    public List<WorldEntity> getEntitiesByType(WorldEntityType type) {
        return entities.values().stream()
                .filter(entity -> entity.getType() == type)
                .collect(Collectors.toList());
    }

    public List<WorldRelationship> outgoing(String entityId) {
        return relationships.values().stream()
                .filter(rel -> rel.getSourceEntityId().equals(entityId))
                .collect(Collectors.toList());
    }

    public List<WorldRelationship> incoming(String entityId) {
        return relationships.values().stream()
                .filter(rel -> rel.getTargetEntityId().equals(entityId))
                .collect(Collectors.toList());
    }

    public Map<String, Set<String>> dependencyAdjacency() {
        Map<String, Set<String>> graph = new HashMap<>();
        for (WorldRelationship relationship : relationships.values()) {
            if (relationship.getRelationshipType() != WorldRelationshipType.DEPENDS_ON) {
                continue;
            }
            graph.computeIfAbsent(relationship.getSourceEntityId(), k -> new HashSet<>())
                    .add(relationship.getTargetEntityId());
        }
        return graph;
    }

    public int pruneStale(Duration staleAfter) {
        LocalDateTime cutoff = LocalDateTime.now().minus(staleAfter);
        Set<String> staleEntityIds = entities.values().stream()
                .filter(entity -> entity.getUpdatedAt().isBefore(cutoff))
                .map(WorldEntity::getEntityId)
                .collect(Collectors.toSet());

        staleEntityIds.forEach(entities::remove);

        relationships.entrySet().removeIf(entry ->
                staleEntityIds.contains(entry.getValue().getSourceEntityId())
                        || staleEntityIds.contains(entry.getValue().getTargetEntityId()));

        return staleEntityIds.size();
    }

    public int removeDanglingRelationships() {
        int before = relationships.size();
        relationships.entrySet().removeIf(entry ->
                !entities.containsKey(entry.getValue().getSourceEntityId())
                        || !entities.containsKey(entry.getValue().getTargetEntityId()));
        return before - relationships.size();
    }

    public int entityCount() {
        return entities.size();
    }

    public int relationshipCount() {
        return relationships.size();
    }

    public List<WorldEntity> entitiesView() {
        return List.copyOf(entities.values());
    }

    public List<WorldRelationship> relationshipsView() {
        return List.copyOf(relationships.values());
    }
}
