package Future.Jarvis.memory.retrieval;

import Future.Jarvis.memory.CognitiveMemoryEntry;
import Future.Jarvis.memory.CognitiveMemoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Advanced memory retrieval engine that uses semantic matching,
 * relevance scoring, and multi-type memory integration.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CognitiveMemoryRetrievalEngine {

    private final CognitiveMemoryService cognitiveMemoryService;

    /**
     * Retrieves the most relevant context for a given user input.
     * Uses multiple strategies: semantic matching, recency, and user profile.
     */
    public String retrieveOptimalContext(String userId, String userInput, int maxItems) {
        log.debug("Retrieving optimal context for user {} with input: {}", userId, userInput);

        List<CognitiveMemoryEntry> relevantMemories = new ArrayList<>();

        // Strategy 1: Direct semantic matching
        relevantMemories.addAll(findSemanticMatches(userId, userInput));

        // Strategy 2: Recent conversation context
        relevantMemories.addAll(getRecentConversationContext(userId));

        // Strategy 3: User profile and preferences
        relevantMemories.addAll(getUserProfileContext(userId));

        // Strategy 4: Task-related memories
        relevantMemories.addAll(findTaskRelatedMemories(userId, userInput));

        // Remove duplicates and score
        List<CognitiveMemoryEntry> uniqueMemories = deduplicateAndScore(relevantMemories, userInput);

        // Sort by relevance and recency
        List<CognitiveMemoryEntry> topMemories = uniqueMemories.stream()
                .sorted(this::compareByRelevanceAndRecency)
                .limit(maxItems)
                .collect(Collectors.toList());

        String context = formatContext(topMemories);
        log.debug("Retrieved {} relevant memories for context", topMemories.size());

        return context;
    }

    /**
     * Finds memories that semantically match the input.
     */
    private List<CognitiveMemoryEntry> findSemanticMatches(String userId, String input) {
        // Simple keyword-based semantic matching
        // In a real implementation, this would use embeddings or NLP
        String[] keywords = extractKeywords(input);

        return cognitiveMemoryService.retrieveRelevantMemories(userId, String.join(" ", keywords), 10)
                .stream()
                .filter(entry -> containsAnyKeyword(entry.getContent(), keywords))
                .collect(Collectors.toList());
    }

    /**
     * Gets recent conversation context.
     */
    private List<CognitiveMemoryEntry> getRecentConversationContext(String userId) {
        return cognitiveMemoryService.retrieveRelevantMemories(userId, null, 5)
                .stream()
                .filter(entry -> entry.getType().name().equals("SHORT_TERM"))
                .collect(Collectors.toList());
    }

    /**
     * Gets user profile context (preferences, patterns).
     */
    private List<CognitiveMemoryEntry> getUserProfileContext(String userId) {
        CognitiveMemoryService.UserProfileIntelligence profile = cognitiveMemoryService.getUserProfile(userId);

        List<CognitiveMemoryEntry> profileContext = new ArrayList<>();
        profileContext.addAll(profile.getPreferences());
        profileContext.addAll(profile.getFacts());

        return profileContext.stream()
                .limit(3) // Limit profile context
                .collect(Collectors.toList());
    }

    /**
     * Finds task-related memories.
     */
    private List<CognitiveMemoryEntry> findTaskRelatedMemories(String userId, String input) {
        if (input.toLowerCase().contains("task") || input.toLowerCase().contains("todo")) {
            return cognitiveMemoryService.retrieveRelevantMemories(userId, "task", 5);
        }
        return new ArrayList<>();
    }

    /**
     * Extracts keywords from input for semantic matching.
     */
    private String[] extractKeywords(String input) {
        return input.toLowerCase()
                .replaceAll("[^a-zA-Z0-9\\s]", "")
                .split("\\s+");
    }

    /**
     * Checks if content contains any of the keywords.
     */
    private boolean containsAnyKeyword(String content, String[] keywords) {
        String lowerContent = content.toLowerCase();
        return Arrays.stream(keywords)
                .anyMatch(keyword -> lowerContent.contains(keyword));
    }

    /**
     * Removes duplicates and re-scores memories.
     */
    private List<CognitiveMemoryEntry> deduplicateAndScore(List<CognitiveMemoryEntry> memories, String input) {
        Map<String, CognitiveMemoryEntry> uniqueMemories = new HashMap<>();

        for (CognitiveMemoryEntry memory : memories) {
            String key = memory.getContent(); // Simple deduplication by content

            if (!uniqueMemories.containsKey(key)) {
                uniqueMemories.put(key, memory);
            } else {
                // Keep the one with higher relevance
                CognitiveMemoryEntry existing = uniqueMemories.get(key);
                if (memory.getRelevanceScore() > existing.getRelevanceScore()) {
                    uniqueMemories.put(key, memory);
                }
            }
        }

        return new ArrayList<>(uniqueMemories.values());
    }

    /**
     * Compares memories by relevance score and recency.
     */
    private int compareByRelevanceAndRecency(CognitiveMemoryEntry a, CognitiveMemoryEntry b) {
        // First by relevance score
        int relevanceCompare = Double.compare(b.getRelevanceScore(), a.getRelevanceScore());
        if (relevanceCompare != 0) {
            return relevanceCompare;
        }

        // Then by recency
        return b.getCreatedAt().compareTo(a.getCreatedAt());
    }

    /**
     * Formats memories into AI context string.
     */
    private String formatContext(List<CognitiveMemoryEntry> memories) {
        if (memories.isEmpty()) {
            return "";
        }

        return memories.stream()
                .map(this::formatMemoryEntry)
                .collect(Collectors.joining("\n"));
    }

    /**
     * Formats a single memory entry.
     */
    private String formatMemoryEntry(CognitiveMemoryEntry entry) {
        String type = entry.getType().name().toLowerCase();
        String role = entry.getRole();
        String content = entry.getContent();

        return String.format("[%s] %s: %s", type, role, content);
    }
}
