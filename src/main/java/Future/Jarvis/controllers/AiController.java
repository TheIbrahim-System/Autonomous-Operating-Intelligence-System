package Future.Jarvis.controllers;

import Future.Jarvis.ai.AiRouterService;
import Future.Jarvis.security.JarvisUserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.constraints.NotBlank;
import java.util.Map;

/**
 * Controller for AI system diagnostics and health checks.
 * Provides information about available AI providers and their status.
 */
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiRouterService aiRouterService;

    /**
     * Get status of all available AI providers.
     * Shows which providers are enabled and what type they are.
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getAiStatus(@AuthenticationPrincipal JarvisUserPrincipal principal) {
        Map<String, Object> status = aiRouterService.getProviderStatus();
        return ResponseEntity.ok(status);
    }

    /**
     * Test endpoint to verify AI routing is working.
     * Authenticated users can test the AI routing system.
     */
    @PostMapping("/test")
    public ResponseEntity<Map<String, String>> testAiRouting(
            @AuthenticationPrincipal JarvisUserPrincipal principal,
            @RequestBody TestPromptRequest request) {

        if (request.prompt() == null || request.prompt().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Prompt cannot be empty"));
        }

        try {
            String response = aiRouterService.ask(request.prompt());
            return ResponseEntity.ok(Map.of(
                    "prompt", request.prompt(),
                    "response", response,
                    "status", "success"
            ));
        } catch (Exception ex) {
            return ResponseEntity.internalServerError().body(Map.of(
                    "error", ex.getMessage(),
                    "status", "failed"
            ));
        }
    }

    /**
     * Request body for test prompt.
     */
    public record TestPromptRequest(
            @NotBlank(message = "Prompt is required")
            String prompt
    ) {}
}

