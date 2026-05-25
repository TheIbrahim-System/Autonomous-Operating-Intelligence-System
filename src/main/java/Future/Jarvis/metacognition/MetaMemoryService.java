package Future.Jarvis.metacognition;

import Future.Jarvis.memory.CognitiveMemoryService;
import Future.Jarvis.metacognition.model.MetaMemoryEntry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class MetaMemoryService {

    private final CognitiveMemoryService cognitiveMemoryService;

    private final Map<Long, Deque<MetaMemoryEntry>> metaMemory = new ConcurrentHashMap<>();
    private static final int MAX_META_ENTRIES = 300;

    public void record(Long userId, String entryType, String content, Map<String, Object> metadata, double confidence) {
        MetaMemoryEntry entry = new MetaMemoryEntry(
                entryType,
                content,
                new HashMap<>(metadata),
                clamp(confidence),
                LocalDateTime.now()
        );

        Deque<MetaMemoryEntry> entries = metaMemory.computeIfAbsent(userId, ignored -> new ArrayDeque<>());
        synchronized (entries) {
            entries.addLast(entry);
            while (entries.size() > MAX_META_ENTRIES) {
                entries.removeFirst();
            }
        }

        cognitiveMemoryService.storeSemantic(
                String.valueOf(userId),
                "[META] " + entryType + ": " + content,
                Map.of(
                        "type", "meta_cognition",
                        "entryType", entryType,
                        "confidence", entry.confidence(),
                        "timestamp", entry.createdAt().toString()
                )
        );
    }

    public List<MetaMemoryEntry> recent(Long userId, int limit) {
        Deque<MetaMemoryEntry> entries = metaMemory.get(userId);
        if (entries == null) {
            return List.of();
        }
        synchronized (entries) {
            List<MetaMemoryEntry> copy = new ArrayList<>(entries);
            Collections.reverse(copy);
            return copy.stream().limit(Math.max(1, limit)).toList();
        }
    }

    public Map<String, Object> summarize(Long userId) {
        List<MetaMemoryEntry> entries = recent(userId, 80);
        Map<String, Long> byType = new HashMap<>();
        double avgConfidence = 0.0;
        for (MetaMemoryEntry entry : entries) {
            byType.merge(entry.entryType(), 1L, Long::sum);
            avgConfidence += entry.confidence();
        }
        if (!entries.isEmpty()) {
            avgConfidence = avgConfidence / entries.size();
        }

        return Map.of(
                "entryCount", entries.size(),
                "avgConfidence", avgConfidence,
                "byType", byType
        );
    }

    private double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
