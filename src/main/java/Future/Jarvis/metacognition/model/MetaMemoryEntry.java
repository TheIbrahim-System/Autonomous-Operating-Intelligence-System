package Future.Jarvis.metacognition.model;

import java.time.LocalDateTime;
import java.util.Map;

public record MetaMemoryEntry(
        String entryType,
        String content,
        Map<String, Object> metadata,
        double confidence,
        LocalDateTime createdAt
) {}
