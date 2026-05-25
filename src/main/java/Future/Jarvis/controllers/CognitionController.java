package Future.Jarvis.controllers;

import Future.Jarvis.cognition.*;
import Future.Jarvis.entities.Goal;
import Future.Jarvis.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

/**
 * REST Controller for Stage 4: Autonomous Cognition + Planning System
 * Provides API endpoints for goal management, cognitive operations, and system monitoring.
 */
@Slf4j
@RestController
@RequestMapping("/api/cognition")
@RequiredArgsConstructor
public class CognitionController {

    private final GoalManagementService goalService;
    private final CognitiveEventBus eventBus;
    private final CognitiveLoopEngine loopEngine;
    private final PlanningEngine planningEngine;
    private final AutonomousExecutionEngine executionEngine;
    private final ReflectiveReasoningEngine reflectionEngine;
    private final InternalStateModel stateModel;
    private final JwtTokenProvider jwtTokenProvider;

    /**
     * Create a new goal
     */
    @PostMapping("/goals/create")
    public ResponseEntity<?> createGoal(
            @RequestHeader("Authorization") String token,
            @RequestBody Map<String, Object> request) {
        try {
            Long userId = extractUserId(token);

            String objective = (String) request.get("objective");
            String description = (String) request.get("description");
            String priorityStr = (String) request.getOrDefault("priority", "MEDIUM");
            String targetDateStr = (String) request.get("targetDate");

            Goal.GoalPriority priority = Goal.GoalPriority.valueOf(priorityStr);
            LocalDateTime targetDate = targetDateStr != null ? LocalDateTime.parse(targetDateStr) : null;

            Goal goal = goalService.createGoal(userId, objective, description, priority, targetDate);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "goalId", goal.getId(),
                    "objective", goal.getObjective(),
                    "status", goal.getStatus()
            ));
        } catch (Exception e) {
            log.error("Error creating goal: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Get active goals
     */
    @GetMapping("/goals/active")
    public ResponseEntity<?> getActiveGoals(@RequestHeader("Authorization") String token) {
        try {
            Long userId = extractUserId(token);
            List<Goal> goals = goalService.getActiveGoals(userId);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "count", goals.size(),
                    "goals", goals
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Get goal statistics
     */
    @GetMapping("/goals/statistics")
    public ResponseEntity<?> getGoalStatistics(@RequestHeader("Authorization") String token) {
        try {
            Long userId = extractUserId(token);
            Map<String, Object> stats = goalService.getGoalStatistics(userId);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "statistics", stats
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Update goal progress
     */
    @PostMapping("/goals/{goalId}/progress")
    public ResponseEntity<?> updateGoalProgress(
            @RequestHeader("Authorization") String token,
            @PathVariable Long goalId,
            @RequestBody Map<String, Object> request) {
        try {
            Long userId = extractUserId(token);
            Integer progress = ((Number) request.get("progress")).intValue();
            String notes = (String) request.getOrDefault("notes", "");

            Goal goal = goalService.updateGoalProgress(userId, goalId, progress, notes);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "goalId", goal.getId(),
                    "progress", goal.getProgressPercentage(),
                    "status", goal.getStatus()
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Complete a goal
     */
    @PostMapping("/goals/{goalId}/complete")
    public ResponseEntity<?> completeGoal(
            @RequestHeader("Authorization") String token,
            @PathVariable Long goalId,
            @RequestBody Map<String, Object> request) {
        try {
            Long userId = extractUserId(token);
            String notes = (String) request.getOrDefault("notes", "Goal completed");

            Goal goal = goalService.completeGoal(userId, goalId, notes);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "goalId", goal.getId(),
                    "status", goal.getStatus()
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Get system state
     */
    @GetMapping("/state")
    public ResponseEntity<?> getSystemState(@RequestHeader("Authorization") String token) {
        try {
            Long userId = extractUserId(token);
            Map<String, Object> state = stateModel.getStateSnapshot(userId);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "state", state
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Get unprocessed events
     */
    @GetMapping("/events/unprocessed")
    public ResponseEntity<?> getUnprocessedEvents(
            @RequestHeader("Authorization") String token,
            @RequestParam(defaultValue = "10") int limit) {
        try {
            Long userId = extractUserId(token);
            var events = eventBus.getUnprocessedEvents(userId).stream()
                    .limit(limit)
                    .toList();

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "count", events.size(),
                    "events", events
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Get autonomous execution candidates
     */
    @GetMapping("/autonomous/candidates")
    public ResponseEntity<?> getAutonomousExecutionCandidates(@RequestHeader("Authorization") String token) {
        try {
            Long userId = extractUserId(token);
            List<AutonomousExecutionEngine.AutonomousExecutionCandidate> candidates =
                    executionEngine.identifyExecutionCandidates(userId.toString());

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "count", candidates.size(),
                    "candidates", candidates
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Execute goal autonomously
     */
    @PostMapping("/autonomous/execute/{goalId}")
    public ResponseEntity<?> executeGoalAutonomously(
            @RequestHeader("Authorization") String token,
            @PathVariable Long goalId,
            @RequestParam(defaultValue = "false") boolean approve) {
        try {
            Long userId = extractUserId(token);
            var result = executionEngine.executeGoalAutonomously(userId.toString(), goalId, approve);

            return ResponseEntity.ok(Map.of(
                    "success", result.getStatus() == AutonomousExecutionEngine.ExecutionStatus.SUCCESS,
                    "status", result.getStatus(),
                    "message", result.getMessage()
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Decompose a goal into subtasks
     */
    @PostMapping("/planning/{goalId}/decompose")
    public ResponseEntity<?> decomposeGoal(
            @RequestHeader("Authorization") String token,
            @PathVariable Long goalId) {
        try {
            Long userId = extractUserId(token);
            var plan = planningEngine.decomposeGoal(userId.toString(), goalId);

            return ResponseEntity.ok(Map.of(
                    "success", !plan.getStatus().equals("ERROR"),
                    "status", plan.getStatus(),
                    "subtaskCount", plan.getSubtaskCount(),
                    "subtasks", plan.getSubtasks()
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Reflect on a completed goal
     */
    @PostMapping("/reflection/{goalId}")
    public ResponseEntity<?> reflectOnGoal(
            @RequestHeader("Authorization") String token,
            @PathVariable Long goalId) {
        try {
            Long userId = extractUserId(token);
            var reflection = reflectionEngine.reflectOnGoal(userId.toString(), goalId);

            return ResponseEntity.ok(Map.of(
                    "success", reflection.getError() == null,
                    "goalId", reflection.getGoalId(),
                    "objective", reflection.getObjective(),
                    "insights", reflection.getInsights(),
                    "error", reflection.getError()
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Get cognitive patterns for user
     */
    @GetMapping("/patterns")
    public ResponseEntity<?> getCognitivePatterns(@RequestHeader("Authorization") String token) {
        try {
            Long userId = extractUserId(token);
            var patterns = reflectionEngine.analyzeCognitivePatterns(userId.toString());

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "patterns", patterns
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Execute a cognitive cycle manually
     */
    @PostMapping("/cycle/run")
    public ResponseEntity<?> runCognitiveCycle(@RequestHeader("Authorization") String token) {
        try {
            Long userId = extractUserId(token);
            var result = loopEngine.executeCognitiveCycleForUser(userId.toString());

            return ResponseEntity.ok(Map.of(
                    "success", result.getStatus().equals("SUCCESS"),
                    "status", result.getStatus(),
                    "observations", result.getObservations(),
                    "execution", result.getExecution(),
                    "error", result.getError()
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Extract userId from JWT token
     */
    private Long extractUserId(String token) {
        String jwtToken = token.replace("Bearer ", "");
        String subject = jwtTokenProvider.extractSubject(jwtToken);
        // Subject is typically the email; use a hash for userId
        return (long) subject.hashCode();
    }
}


