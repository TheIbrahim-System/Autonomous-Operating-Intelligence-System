package Future.Jarvis.services;

import Future.Jarvis.memory.CognitiveMemoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * User Profile Intelligence - Builds and maintains dynamic user models
 * based on behavior patterns, preferences, and interaction history.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserProfileIntelligenceService {

    private final CognitiveMemoryService cognitiveMemoryService;

    /**
     * Builds a comprehensive user profile from memory data.
     */
    public UserProfile buildUserProfile(String userId) {
        log.debug("Building user profile for: {}", userId);

        CognitiveMemoryService.UserProfileIntelligence memoryProfile = cognitiveMemoryService.getUserProfile(userId);

        // Extract preferences
        List<String> preferences = extractPreferences(memoryProfile);

        // Extract behavior patterns
        Map<String, Integer> behaviorPatterns = extractBehaviorPatterns(userId);

        // Extract communication style
        CommunicationStyle commStyle = analyzeCommunicationStyle(userId);

        // Extract usage patterns
        UsagePatterns usagePatterns = analyzeUsagePatterns(userId);

        // Calculate engagement level
        EngagementLevel engagement = calculateEngagementLevel(userId);

        return new UserProfile(userId, preferences, behaviorPatterns, commStyle, usagePatterns, engagement);
    }

    /**
     * Updates user profile with new interaction data.
     */
    public void updateProfile(String userId, String interactionType, Map<String, Object> metadata) {
        log.debug("Updating profile for user {} with interaction: {}", userId, interactionType);

        // Store interaction patterns for future analysis
        cognitiveMemoryService.storeLongTerm(userId,
            "Interaction pattern: " + interactionType,
            Map.of(
                "interaction_type", interactionType,
                "timestamp", System.currentTimeMillis(),
                "metadata", metadata
            ));

        // Extract and store preferences if detectable
        extractAndStorePreferences(userId, interactionType, metadata);
    }

    /**
     * Gets personalized suggestions based on user profile.
     */
    public List<String> getPersonalizedSuggestions(String userId) {
        UserProfile profile = buildUserProfile(userId);
        List<String> suggestions = new ArrayList<>();

        // Task-related suggestions
        if (profile.getBehaviorPatterns().getOrDefault("task_creation", 0) > 5) {
            suggestions.add("You seem to create many tasks. Would you like help organizing them?");
        }

        // Communication style suggestions
        if (profile.getCommunicationStyle() == CommunicationStyle.CONCISE) {
            suggestions.add("I notice you prefer brief responses. I can be more concise.");
        }

        // Usage pattern suggestions
        if (profile.getUsagePatterns().getPeakHour() != -1) {
            suggestions.add("You're most active around " + profile.getUsagePatterns().getPeakHour() + ":00. I'll be ready then!");
        }

        return suggestions;
    }

    // Private helper methods

    private List<String> extractPreferences(CognitiveMemoryService.UserProfileIntelligence memoryProfile) {
        List<String> preferences = new ArrayList<>();

        // Extract from preferences memory
        memoryProfile.getPreferences().forEach(pref -> {
            String content = pref.getContent().toLowerCase();
            if (content.contains("prefer") || content.contains("like") || content.contains("want")) {
                preferences.add(pref.getContent());
            }
        });

        // Extract from facts
        memoryProfile.getFacts().forEach(fact -> {
            String content = fact.getContent().toLowerCase();
            if (content.contains("always") || content.contains("usually") || content.contains("typically")) {
                preferences.add(fact.getContent());
            }
        });

        return preferences.stream().distinct().collect(Collectors.toList());
    }

    private Map<String, Integer> extractBehaviorPatterns(String userId) {
        Map<String, Integer> patterns = new HashMap<>();

        // Get recent interactions
        var recentMemories = cognitiveMemoryService.retrieveRelevantMemories(userId, "", 50);

        for (var memory : recentMemories) {
            Map<String, Object> metadata = memory.getMetadata();
            String interactionType = (String) metadata.get("interaction_type");

            if (interactionType != null) {
                patterns.put(interactionType, patterns.getOrDefault(interactionType, 0) + 1);
            }

            // Count AI actions
            String aiAction = (String) metadata.get("aiAction");
            if (aiAction != null) {
                patterns.put("ai_" + aiAction.toLowerCase(), patterns.getOrDefault("ai_" + aiAction.toLowerCase(), 0) + 1);
            }
        }

        return patterns;
    }

    private CommunicationStyle analyzeCommunicationStyle(String userId) {
        var recentMemories = cognitiveMemoryService.retrieveRelevantMemories(userId, "", 20);

        int totalLength = 0;
        int messageCount = 0;

        for (var memory : recentMemories) {
            if ("user".equals(memory.getMetadata().get("role"))) {
                totalLength += memory.getContent().length();
                messageCount++;
            }
        }

        if (messageCount == 0) return CommunicationStyle.NEUTRAL;

        double avgLength = (double) totalLength / messageCount;

        if (avgLength < 20) return CommunicationStyle.CONCISE;
        if (avgLength > 100) return CommunicationStyle.DETAILED;
        return CommunicationStyle.NEUTRAL;
    }

    private UsagePatterns analyzeUsagePatterns(String userId) {
        // Simple analysis - in production would analyze timestamps
        return new UsagePatterns(-1, "unknown", 0); // Placeholder
    }

    private EngagementLevel calculateEngagementLevel(String userId) {
        var memories = cognitiveMemoryService.retrieveRelevantMemories(userId, "", 100);

        int interactionCount = memories.size();
        long recentInteractions = memories.stream()
                .filter(m -> m.getCreatedAt().isAfter(java.time.Instant.now().minusSeconds(86400))) // Last 24 hours
                .count();

        if (interactionCount > 50 && recentInteractions > 10) return EngagementLevel.HIGH;
        if (interactionCount > 20 && recentInteractions > 5) return EngagementLevel.MEDIUM;
        return EngagementLevel.LOW;
    }

    private void extractAndStorePreferences(String userId, String interactionType, Map<String, Object> metadata) {
        // Extract preferences from successful interactions
        if ("task_creation".equals(interactionType) && Boolean.TRUE.equals(metadata.get("success"))) {
            cognitiveMemoryService.storeSemantic(userId,
                "User successfully creates tasks",
                Map.of("preference", "task_management", "confidence", 0.8));
        }
    }

    // Inner classes

    public static class UserProfile {
        private final String userId;
        private final List<String> preferences;
        private final Map<String, Integer> behaviorPatterns;
        private final CommunicationStyle communicationStyle;
        private final UsagePatterns usagePatterns;
        private final EngagementLevel engagementLevel;

        public UserProfile(String userId, List<String> preferences, Map<String, Integer> behaviorPatterns,
                          CommunicationStyle communicationStyle, UsagePatterns usagePatterns, EngagementLevel engagementLevel) {
            this.userId = userId;
            this.preferences = preferences;
            this.behaviorPatterns = behaviorPatterns;
            this.communicationStyle = communicationStyle;
            this.usagePatterns = usagePatterns;
            this.engagementLevel = engagementLevel;
        }

        public String getUserId() { return userId; }
        public List<String> getPreferences() { return preferences; }
        public Map<String, Integer> getBehaviorPatterns() { return behaviorPatterns; }
        public CommunicationStyle getCommunicationStyle() { return communicationStyle; }
        public UsagePatterns getUsagePatterns() { return usagePatterns; }
        public EngagementLevel getEngagementLevel() { return engagementLevel; }
    }

    public enum CommunicationStyle {
        CONCISE, NEUTRAL, DETAILED
    }

    public enum EngagementLevel {
        LOW, MEDIUM, HIGH
    }

    public static class UsagePatterns {
        private final int peakHour;
        private final String mostActiveDay;
        private final int avgInteractionsPerDay;

        public UsagePatterns(int peakHour, String mostActiveDay, int avgInteractionsPerDay) {
            this.peakHour = peakHour;
            this.mostActiveDay = mostActiveDay;
            this.avgInteractionsPerDay = avgInteractionsPerDay;
        }

        public int getPeakHour() { return peakHour; }
        public String getMostActiveDay() { return mostActiveDay; }
        public int getAvgInteractionsPerDay() { return avgInteractionsPerDay; }
    }
}
