package Future.Jarvis.memory;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Advanced cognitive memory service that supports multiple memory types
 * and intelligent retrieval for context-aware AI interactions.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CognitiveMemoryService {

    private final MemoryService baseMemoryService;

    // In-memory caches for performance
    private final Map<String, List<CognitiveMemoryEntry>> shortTermCache = new ConcurrentHashMap<>();
    private final Map<String, List<CognitiveMemoryEntry>> longTermCache = new ConcurrentHashMap<>();
    private final Map<String, List<CognitiveMemoryEntry>> semanticCache = new ConcurrentHashMap<>();

    // Memory limits
    private static final int MAX_SHORT_TERM = 50;
    private static final int MAX_LONG_TERM = 200;
    private static final int MAX_SEMANTIC = 100;

    /**
     * Stores short-term memory (current session context).
     */
    public void storeShortTerm(String userId, String content, Map<String, Object> metadata) {
        CognitiveMemoryEntry entry = new CognitiveMemoryEntry(userId, MemoryType.SHORT_TERM, content, metadata, 1.0);
        addToCache(shortTermCache, userId, entry, MAX_SHORT_TERM);

        // Also persist to base memory service
        baseMemoryService.saveMemory(userId, MemoryType.SHORT_TERM, content, metadata);

        log.debug("Stored short-term memory for user {}: {}", userId, content.substring(0, Math.min(50, content.length())));
    }

    /**
     * Stores long-term memory (user preferences, patterns).
     */
    public void storeLongTerm(String userId, String content, Map<String, Object> metadata) {
        CognitiveMemoryEntry entry = new CognitiveMemoryEntry(userId, MemoryType.LONG_TERM, content, metadata, 0.8);
        addToCache(longTermCache, userId, entry, MAX_LONG_TERM);

        baseMemoryService.saveLongTermMemory(userId, content, metadata);

        log.debug("Stored long-term memory for user {}: {}", userId, content.substring(0, Math.min(50, content.length())));
    }

    /**
     * Stores semantic memory (facts, insights about user).
     */
    public void storeSemantic(String userId, String content, Map<String, Object> metadata) {
        CognitiveMemoryEntry entry = new CognitiveMemoryEntry(userId, MemoryType.SEMANTIC, content, metadata, 0.9);
        addToCache(semanticCache, userId, entry, MAX_SEMANTIC);

        baseMemoryService.saveSemanticMemory(userId, content, metadata);

        log.debug("Stored semantic memory for user {}: {}", userId, content.substring(0, Math.min(50, content.length())));
    }

    /**
     * Builds comprehensive context for AI processing.
     * Includes relevant memories from all types based on current input.
     */
    public String buildCognitiveContext(String userId, String currentInput, int maxItems) {
        List<CognitiveMemoryEntry> relevantMemories = retrieveRelevantMemories(userId, currentInput, maxItems);

        return relevantMemories.stream()
                .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt())) // Most recent first
                .map(entry -> formatMemoryEntry(entry))
                .collect(Collectors.joining("\n"));
    }

    /**
     * Retrieves relevant memories using semantic matching and recency.
     */
    public List<CognitiveMemoryEntry> retrieveRelevantMemories(String userId, String query, int limit) {
        List<CognitiveMemoryEntry> allRelevant = new ArrayList<>();

        // Get memories from all types
        allRelevant.addAll(getShortTermMemories(userId));
        allRelevant.addAll(getLongTermMemories(userId));
        allRelevant.addAll(getSemanticMemories(userId));

        // Score and rank by relevance
        return allRelevant.stream()
                .map(entry -> scoreRelevance(entry, query))
                .sorted((a, b) -> Double.compare(b.getRelevanceScore(), a.getRelevanceScore()))
                .limit(limit)
                .collect(Collectors.toList());
    }

    /**
     * Gets user profile intelligence (patterns, preferences).
     */
    public UserProfileIntelligence getUserProfile(String userId) {
        List<CognitiveMemoryEntry> longTerm = getLongTermMemories(userId);
        List<CognitiveMemoryEntry> semantic = getSemanticMemories(userId);

        return new UserProfileIntelligence(userId, longTerm, semantic);
    }

    /**
     * Cleans up expired memories.
     */
    public void cleanupExpiredMemories(String userId, long maxAgeSeconds) {
        cleanupCache(shortTermCache, userId, maxAgeSeconds);
        cleanupCache(longTermCache, userId, maxAgeSeconds);
        cleanupCache(semanticCache, userId, maxAgeSeconds);

        log.debug("Cleaned up expired memories for user {}", userId);
    }

    // Private helper methods

    private void addToCache(Map<String, List<CognitiveMemoryEntry>> cache, String userId,
                           CognitiveMemoryEntry entry, int maxSize) {
        List<CognitiveMemoryEntry> entries = cache.computeIfAbsent(
                userId, k -> Collections.synchronizedList(new ArrayList<>()));

        synchronized (entries) {
            entries.add(entry);
            if (entries.size() > maxSize) {
                entries.remove(0); // Remove oldest
            }
        }
    }

    private List<CognitiveMemoryEntry> getShortTermMemories(String userId) {
        return snapshot(shortTermCache.get(userId));
    }

    private List<CognitiveMemoryEntry> getLongTermMemories(String userId) {
        return snapshot(longTermCache.get(userId));
    }

    private List<CognitiveMemoryEntry> getSemanticMemories(String userId) {
        return snapshot(semanticCache.get(userId));
    }

    private CognitiveMemoryEntry scoreRelevance(CognitiveMemoryEntry entry, String query) {
        double score = entry.getRelevanceScore();

        // Boost score for semantic matches
        if (query != null && entry.getContent().toLowerCase().contains(query.toLowerCase())) {
            score += 0.3;
        }

        // Boost score for recent entries
        long hoursSinceCreation = java.time.Duration.between(entry.getCreatedAt(), Instant.now()).toHours();
        if (hoursSinceCreation < 24) {
            score += 0.2;
        }

        return new CognitiveMemoryEntry(
                entry.getUserId(),
                entry.getType(),
                entry.getContent(),
                entry.getMetadata(),
                Math.min(score, 1.0)
        );
    }

    private String formatMemoryEntry(CognitiveMemoryEntry entry) {
        String type = entry.getType().name().toLowerCase();
        String role = entry.getRole();
        String content = entry.getContent();

        return String.format("[%s] %s: %s", type, role, content);
    }

    private void cleanupCache(Map<String, List<CognitiveMemoryEntry>> cache, String userId, long maxAgeSeconds) {
        List<CognitiveMemoryEntry> entries = cache.get(userId);
        if (entries == null) {
            return;
        }
        synchronized (entries) {
            entries.removeIf(entry -> entry.isExpired(maxAgeSeconds));
        }
    }

    private List<CognitiveMemoryEntry> snapshot(List<CognitiveMemoryEntry> entries) {
        if (entries == null) {
            return new ArrayList<>();
        }
        synchronized (entries) {
            return new ArrayList<>(entries);
        }
    }

    /**
     * Inner class for user profile intelligence.
     */
    public static class UserProfileIntelligence {
        private final String userId;
        private final List<CognitiveMemoryEntry> preferences;
        private final List<CognitiveMemoryEntry> facts;

        public UserProfileIntelligence(String userId, List<CognitiveMemoryEntry> preferences, List<CognitiveMemoryEntry> facts) {
            this.userId = userId;
            this.preferences = preferences;
            this.facts = facts;
        }

        public String getUserId() { return userId; }
        public List<CognitiveMemoryEntry> getPreferences() { return preferences; }
        public List<CognitiveMemoryEntry> getFacts() { return facts; }
    }
}
