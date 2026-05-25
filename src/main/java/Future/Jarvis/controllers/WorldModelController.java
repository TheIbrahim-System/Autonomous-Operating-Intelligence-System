package Future.Jarvis.controllers;

import Future.Jarvis.security.JwtTokenProvider;
import Future.Jarvis.world.ContinuousAwarenessEngine;
import Future.Jarvis.world.WorldModelEngine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/world-model")
@RequiredArgsConstructor
public class WorldModelController {

    private final WorldModelEngine worldModelEngine;
    private final ContinuousAwarenessEngine awarenessEngine;
    private final JwtTokenProvider jwtTokenProvider;

    @PostMapping("/refresh")
    public ResponseEntity<?> refreshWorldState(@RequestHeader("Authorization") String token,
                                               @RequestBody(required = false) Map<String, Object> request) {
        try {
            Long userId = extractUserId(token);
            String trigger = request != null && request.get("trigger") != null
                    ? String.valueOf(request.get("trigger"))
                    : "manual_refresh";
            var signal = request != null ? request : Map.<String, Object>of();
            var snapshot = worldModelEngine.refreshWorldState(userId, trigger, signal);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "snapshot", snapshot
            ));
        } catch (Exception ex) {
            log.error("Failed to refresh world state", ex);
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @GetMapping("/state")
    public ResponseEntity<?> getCurrentState(@RequestHeader("Authorization") String token) {
        try {
            Long userId = extractUserId(token);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "snapshot", worldModelEngine.getCurrentSnapshot(userId),
                    "validation", worldModelEngine.validate(userId)
            ));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @GetMapping("/history")
    public ResponseEntity<?> getHistory(@RequestHeader("Authorization") String token,
                                        @RequestParam(defaultValue = "10") int limit) {
        try {
            Long userId = extractUserId(token);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "history", worldModelEngine.getHistory(userId, limit)
            ));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @GetMapping("/graph")
    public ResponseEntity<?> getGraph(@RequestHeader("Authorization") String token) {
        try {
            Long userId = extractUserId(token);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "graph", worldModelEngine.getWorldGraph(userId)
            ));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @GetMapping("/predict")
    public ResponseEntity<?> getPredictions(@RequestHeader("Authorization") String token) {
        try {
            Long userId = extractUserId(token);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "predictions", worldModelEngine.getPredictions(userId)
            ));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @GetMapping("/causal")
    public ResponseEntity<?> getCausalChains(@RequestHeader("Authorization") String token) {
        try {
            Long userId = extractUserId(token);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "causalChains", worldModelEngine.getCausalChains(userId)
            ));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @PostMapping("/simulate")
    public ResponseEntity<?> runSimulation(@RequestHeader("Authorization") String token,
                                           @RequestBody(required = false) Map<String, Object> request) {
        try {
            Long userId = extractUserId(token);
            List<String> strategies = request != null && request.get("strategies") instanceof List<?> list
                    ? list.stream().map(String::valueOf).toList()
                    : List.of();

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "simulations", worldModelEngine.simulate(userId, strategies)
            ));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @GetMapping("/awareness")
    public ResponseEntity<?> awarenessSignals(@RequestHeader("Authorization") String token) {
        try {
            Long userId = extractUserId(token);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "alerts", awarenessEngine.evaluateAwareness(userId)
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
                    "diagnostics", worldModelEngine.diagnostics(userId)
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
