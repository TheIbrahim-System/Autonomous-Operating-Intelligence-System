package Future.Jarvis.perception.services;

import Future.Jarvis.ai.AiRouterService;
import Future.Jarvis.entities.MultimodalContext;
import Future.Jarvis.entities.PerceptualMemory;
import Future.Jarvis.repositories.MultimodalContextRepository;
import Future.Jarvis.repositories.PerceptualMemoryRepository;
import Future.Jarvis.perception.SpeechRecognitionResult;
import Future.Jarvis.perception.VisualAnalysisResult;
import Future.Jarvis.perception.OcrResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Multimodal Context Fusion Engine (CRITICAL)
 *
 * CORE PURPOSE:
 * Merges multiple sensory modalities (text, voice, vision, environment) into
 * a unified cognitive context that the system can reason over.
 *
 * This is the bridge between perception and cognition.
 */
@Slf4j
@Service
public class MultimodalContextFusionService {

    @Autowired
    private PerceptualMemoryRepository perceptualMemoryRepository;

    @Autowired
    private MultimodalContextRepository multimodalContextRepository;

    @Autowired
    private AiRouterService aiRouterService;

    /**
     * MAIN FUSION LOGIC
     * Takes multiple perceptual inputs and creates unified understanding
     */
    public MultimodalContext fusePerceptions(String userId, VoicePerceptionInput voiceInput,
                                             ImagePerceptionInput imageInput,
                                             ScreenPerceptionInput screenInput) {
        log.info("Fusing multimodal perceptions for user: {}", userId);

        MultimodalContext context = new MultimodalContext();
        context.setUserId(userId);
        context.setFusionType("FULL_FUSION");
        context.setCreatedAt(LocalDateTime.now());

        // ==================== Step 1: Collect & Store Perceptions ====================

        Long primaryMemoryId = null;

        if (voiceInput != null && voiceInput.provided) {
            primaryMemoryId = storeVoicePerception(userId, voiceInput);
            context.getIncludedModalities().add("VOICE");
        }

        if (imageInput != null && imageInput.provided) {
            Long memoryId = storeImagePerception(userId, imageInput);
            context.getRelatedPerceptualMemoryIds().add(memoryId);
            context.getIncludedModalities().add("IMAGE");

            if (primaryMemoryId == null) primaryMemoryId = memoryId;
        }

        if (screenInput != null && screenInput.provided) {
            Long memoryId = storeScreenPerception(userId, screenInput);
            context.getRelatedPerceptualMemoryIds().add(memoryId);
            context.getIncludedModalities().add("SCREEN");
            context.setScreenContent(screenInput.getScreenContent());
            context.setEnvironmentalState(screenInput.getEnvironmentalState());

            if (primaryMemoryId == null) primaryMemoryId = memoryId;
        }

        context.setPrimaryPerceptualMemoryId(primaryMemoryId);

        // ==================== Step 2: Synthesize Unified Understanding ====================

        String unifiedUnderstanding = synthesizeUnderstanding(userId, voiceInput, imageInput, screenInput);
        context.setUnifiedUnderstanding(unifiedUnderstanding);

        // ==================== Step 3: Detect Modality Inconsistencies ====================

        String inconsistencies = detectInconsistencies(voiceInput, imageInput, screenInput);
        context.setInconsistencyAnalysis(inconsistencies);

        // ==================== Step 4: Rank Modality Importance ====================

        String priorityRanking = rankModalityImportance(voiceInput, imageInput, screenInput, unifiedUnderstanding);
        context.setPriorityRanking(priorityRanking);

        // ==================== Step 5: Calculate Overall Confidence ====================

        Double confidence = calculateFusionConfidence(voiceInput, imageInput, screenInput);
        context.setOverallConfidence(confidence);

        // ==================== Step 6: Store & Return ====================

        MultimodalContext saved = multimodalContextRepository.save(context);
        log.info("Multimodal context created: {}, confidence: {}", saved.getId(), confidence);

        return saved;
    }

    /**
     * Fuse voice and screen perception (common scenario)
     */
    public MultimodalContext fuseVoiceAndScreen(String userId, SpeechRecognitionResult voiceResult,
                                                String screenContent, String activeApp) {
        log.info("Fusing voice and screen for user: {}", userId);

        VoicePerceptionInput voice = VoicePerceptionInput.builder()
            .transcription(voiceResult.getTranscription())
            .confidence(voiceResult.getConfidence())
            .language(voiceResult.getLanguage())
            .provided(true)
            .build();

        ScreenPerceptionInput screen = ScreenPerceptionInput.builder()
            .screenContent(screenContent)
            .activeApplication(activeApp)
            .environmentalState("Screen context available")
            .provided(true)
            .build();

        return fusePerceptions(userId, voice, null, screen);
    }

    /**
     * Fuse image and screen (visual analysis)
     */
    public MultimodalContext fuseImageAndScreen(String userId, VisualAnalysisResult imageAnalysis,
                                                String screenContent) {
        log.info("Fusing image and screen for user: {}", userId);

        ImagePerceptionInput image = ImagePerceptionInput.builder()
            .description(imageAnalysis.getDescription())
            .detectedObjects(imageAnalysis.getDetectedObjects())
            .confidence(0.8)
            .provided(true)
            .build();

        ScreenPerceptionInput screen = ScreenPerceptionInput.builder()
            .screenContent(screenContent)
            .environmentalState("Visual context available")
            .provided(true)
            .build();

        return fusePerceptions(userId, null, image, screen);
    }

    /**
     * Get most recent valid context for user
     */
    public MultimodalContext getRecentContext(String userId) {
        List<MultimodalContext> contexts = multimodalContextRepository.findValidContexts(userId);
        return contexts.isEmpty() ? null : contexts.get(0);
    }

    /**
     * Get context history for a goal
     */
    public List<MultimodalContext> getContextHistory(String userId, Long goalId) {
        return multimodalContextRepository.findByUserIdAndAssociatedGoalId(userId, goalId);
    }

    /**
     * Enhance AI request with multimodal context
     */
    public String enhancePromptWithContext(String userId, String basePrompt) {
        MultimodalContext context = getRecentContext(userId);

        if (context == null) {
            return basePrompt;
        }

        StringBuilder enhanced = new StringBuilder(basePrompt);
        enhanced.append("\n\n[MULTIMODAL CONTEXT]\n");
        enhanced.append("Modalities available: ").append(context.getIncludedModalities()).append("\n");
        enhanced.append("Understanding: ").append(context.getUnifiedUnderstanding()).append("\n");

        if (context.getScreenContent() != null) {
            enhanced.append("Screen context: ").append(context.getScreenContent()).append("\n");
        }

        return enhanced.toString();
    }

    // ==================== Helper Methods ====================

    private Long storeVoicePerception(String userId, VoicePerceptionInput input) {
        PerceptualMemory memory = PerceptualMemory.builder()
            .userId(userId)
            .modality("VOICE")
            .textualContent(input.transcription)
            .semanticAnalysis(input.semanticAnalysis)
            .confidenceScore(input.confidence)
            .sourceDevice("microphone")
            .isProcessed(true)
            .isIndexed(true)
            .build();

        PerceptualMemory saved = perceptualMemoryRepository.save(memory);
        log.debug("Voice perception stored: {}", saved.getId());
        return saved.getId();
    }

    private Long storeImagePerception(String userId, ImagePerceptionInput input) {
        PerceptualMemory memory = PerceptualMemory.builder()
            .userId(userId)
            .modality("IMAGE")
            .textualContent(input.description)
            .extractedMetadata(input.detectedObjects)
            .confidenceScore(input.confidence)
            .sourceDevice("camera/screenshot")
            .isProcessed(true)
            .isIndexed(true)
            .build();

        PerceptualMemory saved = perceptualMemoryRepository.save(memory);
        log.debug("Image perception stored: {}", saved.getId());
        return saved.getId();
    }

    private Long storeScreenPerception(String userId, ScreenPerceptionInput input) {
        PerceptualMemory memory = PerceptualMemory.builder()
            .userId(userId)
            .modality("SCREENSHOT")
            .textualContent(input.screenContent)
            .environmentState(input.environmentalState)
            .sourceDevice("screen")
            .isProcessed(true)
            .isIndexed(true)
            .build();

        PerceptualMemory saved = perceptualMemoryRepository.save(memory);
        log.debug("Screen perception stored: {}", saved.getId());
        return saved.getId();
    }

    /**
     * Synthesize unified understanding across modalities
     * Uses AI to create coherent interpretation of all inputs
     */
    private String synthesizeUnderstanding(String userId, VoicePerceptionInput voice,
                                          ImagePerceptionInput image, ScreenPerceptionInput screen) {
        StringBuilder prompt = new StringBuilder("Synthesize a unified understanding from:\n");

        if (voice != null && voice.provided) {
            prompt.append("Voice: ").append(voice.transcription).append("\n");
        }
        if (image != null && image.provided) {
            prompt.append("Visual: ").append(image.description).append("\n");
        }
        if (screen != null && screen.provided) {
            prompt.append("Screen: ").append(screen.screenContent).append("\n");
        }

        prompt.append("Create a concise, unified interpretation.");

        // Use AI router to synthesize
            try {
                String synthesized = aiRouterService.ask(prompt.toString());
                log.debug("Synthesized understanding for user: {}", userId);
                return synthesized;
            } catch (Exception e) {
                log.warn("Failed to synthesize understanding: {}", e.getMessage());
                return "Multimodal input received but synthesis pending AI processing";
            }
    }

    /**
     * Detect inconsistencies between modalities
     */
    private String detectInconsistencies(VoicePerceptionInput voice, ImagePerceptionInput image,
                                        ScreenPerceptionInput screen) {
        List<String> inconsistencies = new ArrayList<>();

        // Check for contradictions between voice and visual
        if (voice != null && image != null &&
            voice.transcription != null && image.description != null) {

            // Simple heuristic: if voice mentions "not seeing" but image shows objects
            if (voice.transcription.toLowerCase().contains("can't see") &&
                image.detectedObjects != null && !image.detectedObjects.isEmpty()) {
                inconsistencies.add("Voice: user reports not seeing something; Image: object detected");
            }
        }

        return inconsistencies.isEmpty() ? "No significant inconsistencies" : String.join("; ", inconsistencies);
    }

    /**
     * Rank which modality was most informative
     */
    private String rankModalityImportance(VoicePerceptionInput voice, ImagePerceptionInput image,
                                         ScreenPerceptionInput screen, String understanding) {
        Map<String, Double> scores = new HashMap<>();

        if (voice != null && voice.provided) {
            scores.put("VOICE", voice.confidence);
        }
        if (image != null && image.provided) {
            scores.put("IMAGE", image.confidence);
        }
        if (screen != null && screen.provided) {
            scores.put("SCREEN", 0.9); // Screen is usually high priority
        }

        return scores.entrySet().stream()
            .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
            .map(e -> e.getKey() + "(" + String.format("%.2f", e.getValue()) + ")")
            .toList()
            .toString();
    }

    /**
     * Calculate overall confidence of fused context
     */
    private Double calculateFusionConfidence(VoicePerceptionInput voice, ImagePerceptionInput image,
                                            ScreenPerceptionInput screen) {
        List<Double> confidences = new ArrayList<>();

        if (voice != null && voice.provided) {
            confidences.add(voice.confidence);
        }
        if (image != null && image.provided) {
            confidences.add(image.confidence);
        }
        if (screen != null && screen.provided) {
            confidences.add(0.95); // Screen modality high confidence
        }

        if (confidences.isEmpty()) return 0.5;

        // Average with slight boost for multiple modalities
        double avg = confidences.stream().mapToDouble(Double::doubleValue).average().orElse(0.5);
        double multimodalBoost = 1.0 + (confidences.size() * 0.05);

        return Math.min(avg * multimodalBoost, 1.0);
    }

    // ==================== Input DTOs ====================

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class VoicePerceptionInput {
        private String transcription;
        private Double confidence;
        private String language;
        private String semanticAnalysis;
        @lombok.Builder.Default
        private Boolean provided = false;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class ImagePerceptionInput {
        private String description;
        private String detectedObjects;
        private Double confidence;
        @lombok.Builder.Default
        private Boolean provided = false;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class ScreenPerceptionInput {
        private String screenContent;
        private String activeApplication;
        private String environmentalState;
        @lombok.Builder.Default
        private Boolean provided = false;
    }
}


