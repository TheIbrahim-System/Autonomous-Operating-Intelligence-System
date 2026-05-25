package Future.Jarvis.controllers;

import Future.Jarvis.entities.EnvironmentalEvent;
import Future.Jarvis.entities.MultimodalContext;
import Future.Jarvis.entities.PerceptualMemory;
import Future.Jarvis.perception.services.*;
import Future.Jarvis.security.JarvisUserPrincipal;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;

/**
 * Perception Controller
 * REST endpoints for multimodal perception system
 * Handles voice, vision, screen, and environmental events
 */
@Slf4j
@RestController
@RequestMapping("/api/perception")
public class PerceptionController {

    @Autowired
    private VoiceInteractionService voiceInteractionService;

    @Autowired
    private VisualPerceptionService visualPerceptionService;

    @Autowired
    private MultimodalContextFusionService multimodalContextFusionService;

    @Autowired
    private PerceptualMemoryService perceptualMemoryService;

    @Autowired
    private EnvironmentalEventService environmentalEventService;

    @Autowired
    private MultimodalReasoningService multimodalReasoningService;

    // ==================== Voice Endpoints ====================

    /**
     * Start voice session
     */
    @PostMapping("/voice/session/start")
    public ResponseEntity<Map<String, String>> startVoiceSession(Authentication auth) {
        String userId = String.valueOf(((JarvisUserPrincipal) auth.getPrincipal()).getId());

        var session = voiceInteractionService.startVoiceSession(userId, "api");

        return ResponseEntity.ok(Map.of(
            "sessionId", session.getSessionId(),
            "message", "Voice session started"
        ));
    }

    /**
     * Transcribe audio
     */
    @PostMapping(value = "/voice/transcribe", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> transcribeAudio(@RequestParam("audio") MultipartFile audioFile,
                                                               @RequestParam(defaultValue = "en") String language,
                                                               Authentication auth) throws IOException {
        String userId = String.valueOf(((JarvisUserPrincipal) auth.getPrincipal()).userId());

        var result = voiceInteractionService.transcribeAudio(userId, audioFile.getBytes(), language);

        return ResponseEntity.ok(Map.of(
            "transcription", result.getTranscription(),
            "confidence", result.getConfidence(),
            "language", result.getLanguage(),
            "wordCount", result.getWordCount()
        ));
    }

    /**
     * Synthesize speech
     */
    @PostMapping("/voice/synthesize")
    public ResponseEntity<byte[]> synthesizeSpeech(@RequestBody Map<String, String> request,
                                                   Authentication auth) {
        String userId = String.valueOf(((JarvisUserPrincipal) auth.getPrincipal()).getId());
        String text = request.get("text");
        String voice = request.getOrDefault("voice", "default");

        var result = voiceInteractionService.synthesizeSpeech(userId, text, voice);

        if (!result.getIsSuccessful()) {
            return ResponseEntity.internalServerError().build();
        }

        return ResponseEntity.ok()
            .contentType(MediaType.valueOf("audio/wav"))
            .body(result.getAudioData());
    }

    // ==================== Vision Endpoints ====================

    /**
     * Analyze image
     */
    @PostMapping(value = "/vision/analyze", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> analyzeImage(@RequestParam("image") MultipartFile imageFile,
                                                            Authentication auth) throws IOException {
        String userId = String.valueOf(((JarvisUserPrincipal) auth.getPrincipal()).getId());

        var result = visualPerceptionService.analyzeImage(userId, imageFile.getBytes());

        return ResponseEntity.ok(Map.of(
            "description", result.getDescription(),
            "objects", result.getDetectedObjects(),
            "confidence", result.getVisualComplexity(),
            "sceneType", result.getSceneType()
        ));
    }

    /**
     * Perform OCR
     */
    @PostMapping(value = "/vision/ocr", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> performOcr(@RequestParam("document") MultipartFile documentFile,
                                                          @RequestParam(defaultValue = "image") String fileType,
                                                          Authentication auth) throws IOException {
        String userId = String.valueOf(((JarvisUserPrincipal) auth.getPrincipal()).getId());

        var result = visualPerceptionService.performOcr(userId, documentFile.getBytes(), fileType);

        return ResponseEntity.ok(Map.of(
            "text", result.getExtractedText(),
            "confidence", result.getConfidence(),
            "language", result.getDetectedLanguage(),
            "lineCount", result.getTextLineCount()
        ));
    }

    /**
     * Analyze screenshot
     */
    @PostMapping(value = "/vision/screenshot", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> analyzeScreenshot(@RequestParam("screenshot") MultipartFile screenshotFile,
                                                                 Authentication auth) throws IOException {
        String userId = String.valueOf(((JarvisUserPrincipal) auth.getPrincipal()).getId());

        var result = visualPerceptionService.analyzeScreenshot(userId, screenshotFile.getBytes());

        return ResponseEntity.ok(Map.of(
            "screenContent", result.getScreenContent(),
            "activeApp", result.getActiveApplication(),
            "workflow", result.getDetectedWorkflow(),
            "suggestions", result.getSuggestedNextSteps()
        ));
    }

    // ==================== Multimodal Context Endpoints ====================

    /**
     * Fuse multimodal perceptions
     */
    @PostMapping("/multimodal/fuse")
    public ResponseEntity<Map<String, Object>> fusePerceptions(@RequestBody Map<String, Object> request,
                                                               Authentication auth) {
        String userId = String.valueOf(((JarvisUserPrincipal) auth.getPrincipal()).getId());

        // Parse inputs
        MultimodalContextFusionService.VoicePerceptionInput voice = null;
        MultimodalContextFusionService.ImagePerceptionInput image = null;
        MultimodalContextFusionService.ScreenPerceptionInput screen = null;

        if (request.containsKey("voice")) {
            Map<String, Object> v = (Map<String, Object>) request.get("voice");
            voice = MultimodalContextFusionService.VoicePerceptionInput.builder()
                .transcription((String) v.get("transcription"))
                .confidence((Double) v.get("confidence"))
                .language((String) v.getOrDefault("language", "en"))
                .provided(true)
                .build();
        }

        if (request.containsKey("image")) {
            Map<String, Object> i = (Map<String, Object>) request.get("image");
            image = MultimodalContextFusionService.ImagePerceptionInput.builder()
                .description((String) i.get("description"))
                .detectedObjects((String) i.get("objects"))
                .confidence((Double) i.get("confidence"))
                .provided(true)
                .build();
        }

        if (request.containsKey("screen")) {
            Map<String, Object> s = (Map<String, Object>) request.get("screen");
            screen = MultimodalContextFusionService.ScreenPerceptionInput.builder()
                .screenContent((String) s.get("content"))
                .activeApplication((String) s.get("app"))
                .environmentalState((String) s.get("state"))
                .provided(true)
                .build();
        }

        MultimodalContext context = multimodalContextFusionService.fusePerceptions(userId, voice, image, screen);

        return ResponseEntity.ok(Map.of(
            "contextId", context.getId(),
            "understanding", context.getUnifiedUnderstanding(),
            "confidence", context.getOverallConfidence(),
            "modalities", context.getIncludedModalities()
        ));
    }

    /**
     * Get current multimodal context
     */
    @GetMapping("/multimodal/current")
    public ResponseEntity<Map<String, Object>> getCurrentContext(Authentication auth) {
        String userId = String.valueOf(((JarvisUserPrincipal) auth.getPrincipal()).getId());

        MultimodalContext context = multimodalContextFusionService.getRecentContext(userId);

        if (context == null) {
            return ResponseEntity.ok(Map.of("message", "No recent context"));
        }

        return ResponseEntity.ok(Map.of(
            "contextId", context.getId(),
            "understanding", context.getUnifiedUnderstanding(),
            "confidence", context.getOverallConfidence(),
            "modalities", context.getIncludedModalities(),
            "timestamp", context.getCreatedAt()
        ));
    }

    // ==================== Environmental Event Endpoints ====================

    /**
     * Emit environmental event
     */
    @PostMapping("/events/emit")
    public ResponseEntity<Map<String, Object>> emitEvent(@RequestBody Map<String, Object> request,
                                                         Authentication auth) {
        String userId = String.valueOf(((JarvisUserPrincipal) auth.getPrincipal()).getId());

        String eventType = (String) request.get("eventType");
        String eventData = (String) request.get("eventData");
        Double intensity = ((Number) request.getOrDefault("intensity", 0.5)).doubleValue();

        EnvironmentalEvent event = environmentalEventService.emitEvent(
            userId, eventType, eventData, "api", intensity
        );

        return ResponseEntity.ok(Map.of(
            "eventId", event.getId(),
            "eventType", event.getEventType(),
            "timestamp", event.getEventTimestamp()
        ));
    }

    /**
     * Get pending events
     */
    @GetMapping("/events/pending")
    public ResponseEntity<List<Map<String, Object>>> getPendingEvents(Authentication auth) {
        String userId = String.valueOf(((JarvisUserPrincipal) auth.getPrincipal()).getId());

        List<EnvironmentalEvent> events = environmentalEventService.getPendingEvents(userId);

        List<Map<String, Object>> response = events.stream()
            .map(e -> Map.<String, Object>of(
                "eventId", e.getId(),
                "eventType", e.getEventType(),
                "intensity", e.getIntensity(),
                "timestamp", e.getEventTimestamp()
            ))
            .toList();

        return ResponseEntity.ok(response);
    }

    // ==================== Perceptual Memory Endpoints ====================

    /**
     * Store perception
     */
    @PostMapping(value = "/memory/store", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> storePerception(@RequestParam("modality") String modality,
                                                               @RequestParam(value = "content", required = false) MultipartFile content,
                                                               @RequestParam(value = "text", required = false) String text,
                                                               Authentication auth) throws IOException {
        String userId = String.valueOf(((JarvisUserPrincipal) auth.getPrincipal()).getId());

        byte[] binaryContent = content != null ? content.getBytes() : null;
        PerceptualMemory memory = perceptualMemoryService.storePerception(userId, modality, binaryContent, text, "api");

        return ResponseEntity.ok(Map.of(
            "memoryId", memory.getId(),
            "modality", memory.getModality(),
            "timestamp", memory.getCreatedAt()
        ));
    }

    /**
     * Get perception statistics
     */
    @GetMapping("/memory/statistics")
    public ResponseEntity<Map<String, Object>> getPerceptionStats(Authentication auth) {
        String userId = String.valueOf(((JarvisUserPrincipal) auth.getPrincipal()).getId());

        return ResponseEntity.ok(perceptualMemoryService.getPerceptionStatistics(userId));
    }

    // ==================== Multimodal Reasoning Endpoints ====================

    /**
     * Generate multimodal response
     */
    @PostMapping("/reasoning/response")
    public ResponseEntity<Map<String, String>> generateMultimodalResponse(@RequestBody Map<String, String> request,
                                                                          Authentication auth) {
        String userId = String.valueOf(((JarvisUserPrincipal) auth.getPrincipal()).getId());
        String query = request.get("query");

        String response = multimodalReasoningService.generateMultimodalResponse(userId, query);

        return ResponseEntity.ok(Map.of("response", response));
    }

    /**
     * Answer question with multimodal awareness
     */
    @PostMapping("/reasoning/answer")
    public ResponseEntity<Map<String, String>> answerQuestion(@RequestBody Map<String, String> request,
                                                              Authentication auth) {
        String userId = String.valueOf(((JarvisUserPrincipal) auth.getPrincipal()).getId());
        String question = request.get("question");

        String answer = multimodalReasoningService.answerMultimodalQuestion(userId, question);

        return ResponseEntity.ok(Map.of("answer", answer));
    }

    /**
     * Generate insights
     */
    @GetMapping("/reasoning/insights")
    public ResponseEntity<Map<String, String>> generateInsights(Authentication auth) {
        String userId = String.valueOf(((JarvisUserPrincipal) auth.getPrincipal()).getId());

        String insights = multimodalReasoningService.generateInsights(userId);

        return ResponseEntity.ok(Map.of("insights", insights));
    }

    /**
     * Health check
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "Perception system active"));
    }
}





