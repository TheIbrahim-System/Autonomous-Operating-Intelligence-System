package Future.Jarvis.ai;

import Future.Jarvis.memory.retrieval.CognitiveMemoryRetrievalEngine;
import Future.Jarvis.memory.CognitiveMemoryService;
import Future.Jarvis.services.AiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Contextual AI Enhancement Layer - Enriches AI prompts with relevant memory context
 * before sending to AI providers, enabling context-aware intelligence.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContextualAiEnhancer {

    private final AiService aiService;
    private final AiRouterService aiRouterService;
    private final CognitiveMemoryRetrievalEngine memoryRetrievalEngine;
    private final CognitiveMemoryService cognitiveMemoryService;

    /**
     * Enhances AI requests with contextual memory before processing.
     */
    public StructuredAiResponse askAiWithContext(String userId, String userInput) {
        log.debug("Enhancing AI request with context for user: {}", userId);

        // Retrieve optimal context from memory
        String memoryContext = memoryRetrievalEngine.retrieveOptimalContext(userId, userInput, 8);

        // Build enriched prompt
        String enrichedPrompt = buildEnrichedPrompt(userInput, memoryContext, userId);

        // Get AI response with context
        StructuredAiResponse response = aiService.askAI(enrichedPrompt, memoryContext);

        // Store the interaction in memory for future context
        storeInteractionInMemory(userId, userInput, response);

        log.debug("AI response generated with context for user: {}", userId);
        return response;
    }

    /**
     * Builds an enriched prompt that includes relevant context.
     */
    private String buildEnrichedPrompt(String userInput, String memoryContext, String userId) {
        StringBuilder prompt = new StringBuilder();

        // System instructions
        prompt.append("You are JARVIS, an intelligent assistant with memory of past interactions.\n\n");

        // Memory context
        if (!memoryContext.isEmpty()) {
            prompt.append("RELEVANT CONTEXT FROM MEMORY:\n");
            prompt.append(memoryContext);
            prompt.append("\n\n");
        }

        // User profile intelligence
        CognitiveMemoryService.UserProfileIntelligence profile = cognitiveMemoryService.getUserProfile(userId);
        if (!profile.getPreferences().isEmpty() || !profile.getFacts().isEmpty()) {
            prompt.append("USER PROFILE:\n");
            profile.getPreferences().forEach(pref ->
                prompt.append("- ").append(pref.getContent()).append("\n"));
            profile.getFacts().forEach(fact ->
                prompt.append("- ").append(fact.getContent()).append("\n"));
            prompt.append("\n");
        }

        // Current user input
        prompt.append("CURRENT USER INPUT: ");
        prompt.append(userInput);
        prompt.append("\n\n");

        // Response format instructions
        prompt.append("Respond with a JSON object in this exact format:\n");
        prompt.append("{\"action\": \"CREATE_TASK | SHOW_TASKS | UNKNOWN\", \"title\": \"string if needed\"}\n\n");
        prompt.append("Consider the context and user's history when determining the appropriate action.");

        return prompt.toString();
    }

    /**
     * Stores the AI interaction in memory for future context.
     */
    private void storeInteractionInMemory(String userId, String userInput, StructuredAiResponse response) {
        // Store user input
        cognitiveMemoryService.storeShortTerm(userId, userInput,
            java.util.Map.of("role", "user", "interaction", "ai_request"));

        // Store AI response
        cognitiveMemoryService.storeShortTerm(userId, response.action() + (response.title() != null ? ": " + response.title() : ""),
            java.util.Map.of("role", "assistant", "interaction", "ai_response", "action", response.action()));

        // If this was a task creation, store it as semantic memory
        if ("CREATE_TASK".equals(response.action()) && response.title() != null) {
            cognitiveMemoryService.storeSemantic(userId,
                "User created task: " + response.title(),
                java.util.Map.of("task", response.title(), "action", "created"));
        }

        log.debug("Stored AI interaction in memory for user: {}", userId);
    }

    /**
     * Gets context statistics for monitoring.
     */
    public ContextStats getContextStats(String userId) {
        CognitiveMemoryService.UserProfileIntelligence profile = cognitiveMemoryService.getUserProfile(userId);

        return new ContextStats(
            profile.getPreferences().size(),
            profile.getFacts().size(),
            memoryRetrievalEngine.retrieveOptimalContext(userId, "", 5).split("\n").length
        );
    }

    /**
     * Context statistics for monitoring and debugging.
     */
    public static class ContextStats {
        private final int preferenceCount;
        private final int factCount;
        private final int recentContextItems;

        public ContextStats(int preferenceCount, int factCount, int recentContextItems) {
            this.preferenceCount = preferenceCount;
            this.factCount = factCount;
            this.recentContextItems = recentContextItems;
        }

        public int getPreferenceCount() { return preferenceCount; }
        public int getFactCount() { return factCount; }
        public int getRecentContextItems() { return recentContextItems; }

        @Override
        public String toString() {
            return String.format("ContextStats{preferences=%d, facts=%d, recent=%d}",
                preferenceCount, factCount, recentContextItems);
        }
    }
}
