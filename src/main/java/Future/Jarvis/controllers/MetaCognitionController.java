package Future.Jarvis.controllers;

import Future.Jarvis.metacognition.MetaCognitionEngine;
import Future.Jarvis.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/meta-cognition")
@RequiredArgsConstructor
public class MetaCognitionController {

    private final MetaCognitionEngine metaCognitionEngine;
    private final JwtTokenProvider jwtTokenProvider;

    @PostMapping("/run")
    public ResponseEntity<?> run(@RequestHeader("Authorization") String token,
                                 @RequestBody(required = false) Map<String, Object> request) {
        try {
            Long userId = extractUserId(token);
            String trigger = request != null && request.get("trigger") != null
                    ? String.valueOf(request.get("trigger"))
                    : "manual";
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "snapshot", metaCognitionEngine.runIntrospectionCycle(userId, trigger)
            ));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @GetMapping("/state")
    public ResponseEntity<?> state(@RequestHeader("Authorization") String token) {
        try {
            Long userId = extractUserId(token);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "snapshot", metaCognitionEngine.latest(userId)
            ));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @GetMapping("/history")
    public ResponseEntity<?> history(@RequestHeader("Authorization") String token,
                                     @RequestParam(defaultValue = "10") int limit) {
        try {
            Long userId = extractUserId(token);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "history", metaCognitionEngine.history(userId, limit)
            ));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @GetMapping("/diagnostics")
    public ResponseEntity<?> diagnostics(@RequestHeader("Authorization") String token) {
        try {
            Long userId = extractUserId(token);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "diagnostics", metaCognitionEngine.diagnostics(userId)
            ));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @PostMapping("/rollback")
    public ResponseEntity<?> rollback(@RequestHeader("Authorization") String token,
                                      @RequestBody Map<String, String> request) {
        try {
            Long userId = extractUserId(token);
            String reason = request.getOrDefault("reason", "manual_rollback");
            boolean rolledBack = metaCognitionEngine.rollbackOptimization(userId, reason);
            return ResponseEntity.ok(Map.of(
                    "success", rolledBack,
                    "rolledBack", rolledBack,
                    "reason", reason
            ));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    private Long extractUserId(String token) {
        String jwtToken = token.replace("Bearer ", "");
        String subject = jwtTokenProvider.extractSubject(jwtToken);
        return (long) subject.hashCode();
    }
}
