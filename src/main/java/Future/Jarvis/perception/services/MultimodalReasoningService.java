package Future.Jarvis.perception.services;

import Future.Jarvis.ai.AiRouterService;
import Future.Jarvis.entities.MultimodalContext;
import Future.Jarvis.repositories.MultimodalContextRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Multimodal Reasoning Engine
 *
 * Extends AI reasoning to incorporate multiple sensory modalities.
 * Answers questions considering voice, visual, screen, and contextual data simultaneously.
 */
@Slf4j
@Service
public class MultimodalReasoningService {

    @Autowired
    private MultimodalContextRepository multimodalContextRepository;

    @Autowired
    private AiRouterService aiRouterService;

    @Autowired
    private PerceptualMemoryService perceptualMemoryService;

    /**
     * Generate reasoning response considering multimodal context
     */
    public String generateMultimodalResponse(String userId, String userQuery) {
        log.info("Generating multimodal response for user: {}", userId);

        // Get recent multimodal context
        MultimodalContext context = multimodalContextRepository.findMostRecentContext(userId).orElse(null);

        if (context == null) {
            // Fallback to text-only reasoning
            return aiRouterService.ask(userQuery);
        }

        // Build enhanced prompt with multimodal context
        String enhancedPrompt = buildEnhancedPrompt(userQuery, context);

        // Route to AI with enhanced prompt
        String response = aiRouterService.ask(enhancedPrompt);

        log.info("Multimodal response generated for user: {}", userId);
        return response;
    }

    /**
     * Reason about inconsistencies between modalities
     */
    public String reasonAboutInconsistencies(String userId, MultimodalContext context) {
        log.info("Reasoning about inconsistencies for user: {}", userId);

        if (context == null || context.getInconsistencyAnalysis() == null) {
            return "No inconsistencies detected";
        }

        String prompt = String.format(
            "Analyze these perceptual inconsistencies and suggest resolutions:\n%s\n\n" +
            "What could explain these differences? Which modality is most reliable?",
            context.getInconsistencyAnalysis()
        );

        return aiRouterService.ask(prompt);
    }

    /**
     * Generate multimodal insights
     */
    public String generateInsights(String userId) {
        log.info("Generating multimodal insights for user: {}", userId);

        List<MultimodalContext> contexts = multimodalContextRepository.findValidContexts(userId);

        if (contexts.isEmpty()) {
            return "No sufficient perceptual data for insights";
        }

        StringBuilder prompt = new StringBuilder(
            "Based on the following multimodal perceptual patterns, generate insights about the user's current state and potential next steps:\n\n"
        );

        for (MultimodalContext ctx : contexts.stream().limit(5).toList()) {
            prompt.append("Context: ").append(ctx.getUnifiedUnderstanding()).append("\n");
            prompt.append("Modalities: ").append(ctx.getIncludedModalities()).append("\n");
            prompt.append("Confidence: ").append(ctx.getOverallConfidence()).append("\n\n");
        }

        return aiRouterService.ask(prompt.toString());
    }

    /**
     * Reason about what the user is currently doing
     */
    public String inferUserActivity(String userId, MultimodalContext context) {
        log.info("Inferring user activity for user: {}", userId);

        String prompt = String.format(
            "Based on this multimodal context, infer what the user is currently doing:\n\n" +
            "Understanding: %s\n" +
            "Screen: %s\n" +
            "Application: %s\n\n" +
            "Describe their likely activity and suggest how to assist.",
            context.getUnifiedUnderstanding(),
            context.getScreenContent() != null ? context.getScreenContent() : "N/A",
            context.getEnvironmentalState() != null ? context.getEnvironmentalState() : "N/A"
        );

        return aiRouterService.ask(prompt);
    }

    /**
     * Predict next user actions based on multimodal patterns
     */
    public String predictNextActions(String userId) {
        log.info("Predicting next actions for user: {}", userId);

        List<MultimodalContext> contexts = multimodalContextRepository.findValidContexts(userId)
            .stream()
            .limit(10)
            .toList();

        if (contexts.isEmpty()) {
            return "Insufficient context for prediction";
        }

        StringBuilder prompt = new StringBuilder(
            "Based on the user's recent multimodal activities and patterns, predict their likely next actions:\n\n"
        );

        for (MultimodalContext ctx : contexts) {
            prompt.append("- ").append(ctx.getUnifiedUnderstanding()).append("\n");
        }

        prompt.append("\nProvide 3-5 predicted next actions with confidence levels.");

        return aiRouterService.ask(prompt.toString());
    }

    /**
     * Identify perceptual patterns
     */
    public String identifyPatterns(String userId) {
        log.info("Identifying perceptual patterns for user: {}", userId);

        List<MultimodalContext> contexts = multimodalContextRepository.findValidContexts(userId);

        if (contexts.size() < 3) {
            return "Insufficient data for pattern detection";
        }

        StringBuilder prompt = new StringBuilder(
            "Analyze these multimodal contexts and identify recurring patterns:\n\n"
        );

        for (MultimodalContext ctx : contexts.stream().limit(10).toList()) {
            prompt.append(ctx.getUnifiedUnderstanding()).append(" | ");
            prompt.append("Modalities: ").append(ctx.getIncludedModalities()).append("\n");
        }

        prompt.append("\nWhat patterns emerge? How should the system adapt?");

        return aiRouterService.ask(prompt.toString());
    }

    /**
     * Reason about visual context
     */
    public String reasonAboutVisuals(String userId, MultimodalContext context) {
        log.info("Reasoning about visuals for user: {}", userId);

        if (!context.getIncludedModalities().contains("IMAGE")) {
            return "No visual modality in context";
        }

        String prompt = String.format(
            "Provide detailed reasoning about the visual context:\n%s\n\n" +
            "What does this visual information tell us about the user's current task?",
            context.getImageAnalysis() != null ? context.getImageAnalysis() : "Visual data available"
        );

        return aiRouterService.ask(prompt);
    }

    /**
     * Cross-reference information across modalities
     */
    public Map<String, String> crossReferenceModalities(String userId, MultimodalContext context) {
        log.info("Cross-referencing modalities for user: {}", userId);

        Map<String, String> crossRef = new HashMap<>();

        if (context.getIncludedModalities().contains("VOICE")) {
            crossRef.put("VOICE_ANALYSIS", generateAnalysisForModality(userId, "VOICE", context));
        }

        if (context.getIncludedModalities().contains("IMAGE")) {
            crossRef.put("IMAGE_ANALYSIS", generateAnalysisForModality(userId, "IMAGE", context));
        }

        if (context.getIncludedModalities().contains("SCREEN")) {
            crossRef.put("SCREEN_ANALYSIS", generateAnalysisForModality(userId, "SCREEN", context));
        }

        // Synthesize cross-modality insights
        crossRef.put("SYNTHESIS", synthesizeModalityCrossReference(crossRef));

        return crossRef;
    }

    /**
     * Generate question answering with multimodal awareness
     */
    public String answerMultimodalQuestion(String userId, String question) {
        log.info("Answering question with multimodal awareness for user: {}", userId);

        MultimodalContext context = multimodalContextRepository.findMostRecentContext(userId).orElse(null);

        String prompt = question;
        if (context != null) {
            prompt = String.format(
                "Question: %s\n\n" +
                "[CONTEXT]\n" +
                "Recent understanding: %s\n" +
                "Available modalities: %s\n" +
                "Screen state: %s\n\n" +
                "Answer the question considering this context.",
                question,
                context.getUnifiedUnderstanding(),
                context.getIncludedModalities(),
                context.getScreenContent() != null ? context.getScreenContent() : "N/A"
            );
        }

        return aiRouterService.ask(prompt);
    }

    // ==================== Helper Methods ====================

    private String buildEnhancedPrompt(String userQuery, MultimodalContext context) {
        StringBuilder prompt = new StringBuilder(userQuery);
        prompt.append("\n\n[MULTIMODAL CONTEXT]\n");

        prompt.append("User's perceptual understanding: ").append(context.getUnifiedUnderstanding()).append("\n");

        if (context.getScreenContent() != null) {
            prompt.append("Current screen state: ").append(context.getScreenContent()).append("\n");
        }

        if (context.getIncludedModalities() != null) {
            prompt.append("Available modalities: ").append(context.getIncludedModalities()).append("\n");
        }

        if (context.getInconsistencyAnalysis() != null) {
            prompt.append("Potential inconsistencies: ").append(context.getInconsistencyAnalysis()).append("\n");
        }

        prompt.append("Overall context confidence: ").append(context.getOverallConfidence()).append("\n");

        prompt.append("\nConsider this context when responding. Adapt your answer to the user's actual situation.");

        return prompt.toString();
    }

    private String generateAnalysisForModality(String userId, String modality, MultimodalContext context) {
        String prompt = String.format(
            "Analyze the %s modality component of this context:\n%s",
            modality,
            context.getUnifiedUnderstanding()
        );
        return aiRouterService.ask(prompt);
    }

    private String synthesizeModalityCrossReference(Map<String, String> crossRef) {
        // Combine all modality analyses
        StringBuilder synthesis = new StringBuilder("Cross-modality synthesis:\n");
        for (String analysis : crossRef.values()) {
            synthesis.append(analysis).append("\n");
        }
        return synthesis.toString();
    }
}



