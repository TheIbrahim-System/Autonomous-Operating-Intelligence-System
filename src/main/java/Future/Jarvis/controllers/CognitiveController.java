package Future.Jarvis.controllers;

import Future.Jarvis.ai.ContextualAiEnhancer;
import Future.Jarvis.ai.FeedbackLoopSystem;
import Future.Jarvis.memory.CognitiveMemoryService;
import Future.Jarvis.services.AgentService;
import Future.Jarvis.services.UserProfileIntelligenceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Cognitive Controller - Provides endpoints for advanced cognitive features,
 * memory management, user profiling, and system monitoring.
 */
@Slf4j
@RestController
@RequestMapping("/api/cognitive")
@RequiredArgsConstructor
public class CognitiveController {

    private final CognitiveMemoryService cognitiveMemoryService;
    private final ContextualAiEnhancer contextualAiEnhancer;
    private final FeedbackLoopSystem feedbackLoopSystem;
    private final UserProfileIntelligenceService userProfileService;
    private final AgentService agentService;

    /**
     * Gets user profile intelligence.
     */
    @GetMapping("/profile")
    public ResponseEntity<?> getUserProfile(@AuthenticationPrincipal UserDetails userDetails) {
        try {
            String userId = userDetails.getUsername(); // Assuming username is user ID
            var profile = userProfileService.buildUserProfile(userId);

            return ResponseEntity.ok(Map.of(
                "userId", profile.getUserId(),
                "preferences", profile.getPreferences(),
                "behaviorPatterns", profile.getBehaviorPatterns(),
                "communicationStyle", profile.getCommunicationStyle(),
                "engagementLevel", profile.getEngagementLevel()
            ));
        } catch (Exception e) {
            log.error("Error getting user profile", e);
            return ResponseEntity.internalServerError().body(Map.of("error", "Failed to retrieve profile"));
        }
    }

    /**
     * Gets personalized suggestions for the user.
     */
    @GetMapping("/suggestions")
    public ResponseEntity<?> getPersonalizedSuggestions(@AuthenticationPrincipal UserDetails userDetails) {
        try {
            String userId = userDetails.getUsername();
            var suggestions = userProfileService.getPersonalizedSuggestions(userId);

            return ResponseEntity.ok(Map.of("suggestions", suggestions));
        } catch (Exception e) {
            log.error("Error getting suggestions", e);
            return ResponseEntity.internalServerError().body(Map.of("error", "Failed to get suggestions"));
        }
    }

    /**
     * Gets AI performance metrics.
     */
    @GetMapping("/ai/performance")
    public ResponseEntity<?> getAiPerformance(@AuthenticationPrincipal UserDetails userDetails) {
        try {
            String userId = userDetails.getUsername();
            var metrics = feedbackLoopSystem.analyzePerformance(userId);

            return ResponseEntity.ok(Map.of(
                "successRate", metrics.getSuccessRate(),
                "totalInteractions", metrics.getTotalInteractions(),
                "taskCreations", metrics.getTaskCreations(),
                "taskQueries", metrics.getTaskQueries(),
                "summary", metrics.toString()
            ));
        } catch (Exception e) {
            log.error("Error getting AI performance", e);
            return ResponseEntity.internalServerError().body(Map.of("error", "Failed to get performance metrics"));
        }
    }

    /**
     * Gets context statistics for debugging.
     */
    @GetMapping("/context/stats")
    public ResponseEntity<?> getContextStats(@AuthenticationPrincipal UserDetails userDetails) {
        try {
            String userId = userDetails.getUsername();
            var stats = contextualAiEnhancer.getContextStats(userId);

            return ResponseEntity.ok(Map.of(
                "preferenceCount", stats.getPreferenceCount(),
                "factCount", stats.getFactCount(),
                "recentContextItems", stats.getRecentContextItems(),
                "summary", stats.toString()
            ));
        } catch (Exception e) {
            log.error("Error getting context stats", e);
            return ResponseEntity.internalServerError().body(Map.of("error", "Failed to get context stats"));
        }
    }

    /**
     * Processes complex multi-step tasks.
     */
    @PostMapping("/task/complex")
    public ResponseEntity<?> processComplexTask(
            @RequestBody Map<String, String> request,
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            String input = request.get("input");
            if (input == null || input.trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Input is required"));
            }

            // Parse user ID from username (assuming it's numeric)
            Long userId = Long.valueOf(userDetails.getUsername());

            var result = agentService.processComplexTask(input, userId);

            return ResponseEntity.ok(Map.of(
                "action", result.action(),
                "message", result.message(),
                "data", result.data()
            ));
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid user ID format"));
        } catch (Exception e) {
            log.error("Error processing complex task", e);
            return ResponseEntity.internalServerError().body(Map.of("error", "Failed to process complex task"));
        }
    }

    /**
     * Gets learning insights for the user.
     */
    @GetMapping("/learning/insights")
    public ResponseEntity<?> getLearningInsights(
            @RequestParam String input,
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            String userId = userDetails.getUsername();
            String insights = feedbackLoopSystem.getLearningInsights(userId, input);

            return ResponseEntity.ok(Map.of("insights", insights));
        } catch (Exception e) {
            log.error("Error getting learning insights", e);
            return ResponseEntity.internalServerError().body(Map.of("error", "Failed to get learning insights"));
        }
    }

    /**
     * Manually triggers memory cleanup.
     */
    @PostMapping("/memory/cleanup")
    public ResponseEntity<?> cleanupMemory(@AuthenticationPrincipal UserDetails userDetails) {
        try {
            String userId = userDetails.getUsername();
            cognitiveMemoryService.cleanupExpiredMemories(userId, 86400); // 24 hours

            return ResponseEntity.ok(Map.of("message", "Memory cleanup completed for user: " + userId));
        } catch (Exception e) {
            log.error("Error during memory cleanup", e);
            return ResponseEntity.internalServerError().body(Map.of("error", "Failed to cleanup memory"));
        }
    }

    /**
     * Gets memory statistics.
     */
    @GetMapping("/memory/stats")
    public ResponseEntity<?> getMemoryStats(@AuthenticationPrincipal UserDetails userDetails) {
        try {
            String userId = userDetails.getUsername();

            var shortTerm = cognitiveMemoryService.getUserProfile(userId).getPreferences().size();
            var longTerm = cognitiveMemoryService.getUserProfile(userId).getFacts().size();

            return ResponseEntity.ok(Map.of(
                "userId", userId,
                "shortTermMemories", shortTerm,
                "longTermMemories", longTerm,
                "totalMemories", shortTerm + longTerm
            ));
        } catch (Exception e) {
            log.error("Error getting memory stats", e);
            return ResponseEntity.internalServerError().body(Map.of("error", "Failed to get memory stats"));
        }
    }
}
