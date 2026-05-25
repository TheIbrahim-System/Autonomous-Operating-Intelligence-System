package Future.Jarvis.controllers;

import Future.Jarvis.embodied.EmbodiedControlEngine;
import Future.Jarvis.embodied.model.EmbodiedCommand;
import Future.Jarvis.embodied.model.SensorReading;
import Future.Jarvis.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/embodied")
@RequiredArgsConstructor
public class EmbodiedControlController {

    private final EmbodiedControlEngine embodiedControlEngine;
    private final JwtTokenProvider jwtTokenProvider;

    @PostMapping("/execute")
    public ResponseEntity<?> execute(@RequestHeader("Authorization") String token,
                                     @RequestBody Map<String, Object> request) {
        try {
            Long userId = extractUserId(token);
            EmbodiedCommand command = toCommand(userId, request);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "report", embodiedControlEngine.execute(command)
            ));
        } catch (Exception ex) {
            log.error("Embodied execution failed", ex);
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @PostMapping("/simulate")
    public ResponseEntity<?> simulate(@RequestHeader("Authorization") String token,
                                      @RequestBody Map<String, Object> request) {
        try {
            Long userId = extractUserId(token);
            EmbodiedCommand command = toCommand(userId, request);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "simulation", embodiedControlEngine.simulate(command)
            ));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @PostMapping("/sensor/ingest")
    public ResponseEntity<?> ingest(@RequestHeader("Authorization") String token,
                                    @RequestBody Map<String, Object> request) {
        try {
            Long userId = extractUserId(token);
            SensorReading reading = new SensorReading(
                    String.valueOf(request.getOrDefault("sensorId", "sensor-" + System.nanoTime())),
                    String.valueOf(request.getOrDefault("sensorType", "telemetry")),
                    String.valueOf(request.getOrDefault("source", "api")),
                    toMap(request.get("reading")),
                    toDouble(request.getOrDefault("confidence", 0.7)),
                    LocalDateTime.now()
            );
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "state", embodiedControlEngine.ingestAndRefresh(userId, reading)
            ));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @PostMapping("/emergency-stop")
    public ResponseEntity<?> emergencyStop(@RequestHeader("Authorization") String token,
                                           @RequestBody(required = false) Map<String, String> request) {
        try {
            Long userId = extractUserId(token);
            String reason = request == null ? "manual" : request.getOrDefault("reason", "manual");
            embodiedControlEngine.triggerEmergencyStop(userId, reason);
            return ResponseEntity.ok(Map.of("success", true, "status", "EMERGENCY_STOP_TRIGGERED", "reason", reason));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @PostMapping("/resume")
    public ResponseEntity<?> resume(@RequestHeader("Authorization") String token) {
        try {
            Long userId = extractUserId(token);
            embodiedControlEngine.clearEmergencyStop(userId);
            return ResponseEntity.ok(Map.of("success", true, "status", "RESUMED"));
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
                    "latest", embodiedControlEngine.latest(userId)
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
                    "history", embodiedControlEngine.history(userId, limit)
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
                    "diagnostics", embodiedControlEngine.diagnostics(userId)
            ));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @PostMapping("/awareness/refresh")
    public ResponseEntity<?> refreshAwareness(@RequestHeader("Authorization") String token,
                                              @RequestBody(required = false) Map<String, Object> request) {
        try {
            Long userId = extractUserId(token);
            String trigger = request == null ? "manual" : String.valueOf(request.getOrDefault("trigger", "manual"));
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "awareness", embodiedControlEngine.refreshEmbodiedAwareness(userId, trigger)
            ));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    private EmbodiedCommand toCommand(Long userId, Map<String, Object> request) {
        return new EmbodiedCommand(
                String.valueOf(request.getOrDefault("commandId", UUID.randomUUID().toString())),
                userId,
                String.valueOf(request.getOrDefault("objective", "embodied_task")),
                request.get("targetObject") != null ? String.valueOf(request.get("targetObject")) : null,
                request.get("targetZone") != null ? String.valueOf(request.get("targetZone")) : null,
                request.get("requiredDeviceType") != null ? String.valueOf(request.get("requiredDeviceType")) : null,
                toDouble(request.getOrDefault("maxVelocity", 0.7)),
                Boolean.parseBoolean(String.valueOf(request.getOrDefault("requiresHumanConfirmation", "false"))),
                toMap(request.getOrDefault("context", Map.of())),
                LocalDateTime.now()
        );
    }

    private Map<String, Object> toMap(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> out = new HashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                out.put(String.valueOf(entry.getKey()), entry.getValue());
            }
            return out;
        }
        return Map.of();
    }

    private double toDouble(Object value) {
        if (value instanceof Number n) {
            return n.doubleValue();
        }
        try {
            return Double.parseDouble(String.valueOf(value));
        } catch (Exception ex) {
            return 0.0;
        }
    }

    private Long extractUserId(String token) {
        String jwtToken = token.replace("Bearer ", "");
        String subject = jwtTokenProvider.extractSubject(jwtToken);
        return (long) subject.hashCode();
    }
}
