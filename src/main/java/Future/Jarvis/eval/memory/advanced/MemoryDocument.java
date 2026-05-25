package Future.Jarvis.eval.memory.advanced;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Plain-data memory record used by the hybrid retriever and the advanced
 * memory types (episodic / semantic / procedural / temporal / graph).
 *
 * Deliberately decoupled from the existing {@code Future.Jarvis.memory.MemoryEntry}
 * Spring entities — the eval system must not depend on JPA classes. A converter
 * bridges between the two.
 */
public final class MemoryDocument {

    public enum Kind { EPISODIC, SEMANTIC, PROCEDURAL, TEMPORAL, GRAPH }

    private final String id;
    private final Kind kind;
    private final String text;
    private final Instant createdAt;
    private final Map<String, Object> attributes;
    private final List<String> causalParents;
    private final List<String> tags;

    public MemoryDocument(String id, Kind kind, String text, Instant createdAt,
                          Map<String, Object> attributes, List<String> causalParents, List<String> tags) {
        this.id = Objects.requireNonNull(id);
        this.kind = kind == null ? Kind.SEMANTIC : kind;
        this.text = text == null ? "" : text;
        this.createdAt = createdAt == null ? Instant.now() : createdAt;
        this.attributes = attributes == null ? Map.of() : Map.copyOf(attributes);
        this.causalParents = causalParents == null ? List.of() : List.copyOf(causalParents);
        this.tags = tags == null ? List.of() : List.copyOf(tags);
    }

    public String id() { return id; }
    public Kind kind() { return kind; }
    public String text() { return text; }
    public Instant createdAt() { return createdAt; }
    public Map<String, Object> attributes() { return attributes; }
    public List<String> causalParents() { return causalParents; }
    public List<String> tags() { return tags; }
}
