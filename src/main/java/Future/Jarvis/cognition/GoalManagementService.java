package Future.Jarvis.cognition;

import Future.Jarvis.entities.Goal;
import Future.Jarvis.repositories.GoalRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Goal Management System for Stage 4: Autonomous Cognition + Planning
 * Manages long-term and short-term goals with tracking, prioritization, and execution history.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GoalManagementService {

    private final GoalRepository goalRepository;
    private final CognitiveObservabilityService observabilityService;

    /**
     * Create a new goal
     */
    public Goal createGoal(Long userId, String objective, String description,
                          Goal.GoalPriority priority, LocalDateTime targetDate) {
        log.info("Creating goal for user {}: {}", userId, objective);

        Goal goal = Goal.builder()
                .userId(userId)
                .objective(objective)
                .description(description)
                .status(Goal.GoalStatus.ACTIVE)
                .priority(priority)
                .progressPercentage(0)
                .createdAt(LocalDateTime.now())
                .targetDate(targetDate)
                .executionCount(0)
                .confidenceScore(0.7)
                .build();

        Goal saved = goalRepository.save(goal);
        observabilityService.logGoalCreated(userId, saved);
        return saved;
    }

    /**
     * Update goal progress
     */
    public Goal updateGoalProgress(Long userId, Long goalId, Integer progressPercentage,
                                  String reflectionNotes) {
        Goal goal = goalRepository.findByIdAndUserId(goalId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Goal not found"));

        goal.setProgressPercentage(progressPercentage);
        goal.setReflectionNotes(reflectionNotes);
        goal.setLastExecutedAt(LocalDateTime.now());

        if (progressPercentage >= 100) {
            goal.setStatus(Goal.GoalStatus.COMPLETED);
            goal.setCompletedAt(LocalDateTime.now());
            observabilityService.logGoalCompleted(userId, goal);
        }

        // Increment execution count
        goal.setExecutionCount((goal.getExecutionCount() != null ? goal.getExecutionCount() : 0) + 1);

        Goal updated = goalRepository.save(goal);
        log.info("Updated goal {} for user {}: progress={}%", goalId, userId, progressPercentage);
        return updated;
    }

    /**
     * Complete a goal
     */
    public Goal completeGoal(Long userId, Long goalId, String completionNotes) {
        Goal goal = goalRepository.findByIdAndUserId(goalId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Goal not found"));

        goal.setStatus(Goal.GoalStatus.COMPLETED);
        goal.setCompletedAt(LocalDateTime.now());
        goal.setProgressPercentage(100);
        goal.setReflectionNotes(completionNotes);

        Goal updated = goalRepository.save(goal);
        observabilityService.logGoalCompleted(userId, updated);
        log.info("Goal {} completed for user {}", goalId, userId);
        return updated;
    }

    /**
     * Mark a goal as failed
     */
    public Goal failGoal(Long userId, Long goalId, String reason) {
        Goal goal = goalRepository.findByIdAndUserId(goalId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Goal not found"));

        goal.setStatus(Goal.GoalStatus.FAILED);
        goal.setReflectionNotes("Failed: " + reason);
        goal.setCurrentObstacles(reason);

        Goal updated = goalRepository.save(goal);
        observabilityService.logGoalFailed(userId, updated);
        log.warn("Goal {} failed for user {}: {}", goalId, userId, reason);
        return updated;
    }

    /**
     * Pause a goal
     */
    public Goal pauseGoal(Long userId, Long goalId) {
        Goal goal = goalRepository.findByIdAndUserId(goalId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Goal not found"));

        goal.setStatus(Goal.GoalStatus.PAUSED);
        return goalRepository.save(goal);
    }

    /**
     * Resume a paused goal
     */
    public Goal resumeGoal(Long userId, Long goalId) {
        Goal goal = goalRepository.findByIdAndUserId(goalId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Goal not found"));

        if (goal.getStatus() != Goal.GoalStatus.PAUSED) {
            throw new IllegalStateException("Goal must be paused to resume");
        }

        goal.setStatus(Goal.GoalStatus.ACTIVE);
        return goalRepository.save(goal);
    }

    /**
     * Get all active goals for a user
     */
    public List<Goal> getActiveGoals(Long userId) {
        return goalRepository.findByUserIdAndStatus(userId, Goal.GoalStatus.ACTIVE)
                .stream()
                .sorted(Comparator.comparing(Goal::getPriority).reversed()
                        .thenComparing(Goal::getCreatedAt))
                .collect(Collectors.toList());
    }

    /**
     * Get highest priority active goal (focus goal)
     */
    public Optional<Goal> getFocusGoal(Long userId) {
        List<Goal> activeGoals = getActiveGoals(userId);
        return activeGoals.stream().findFirst();
    }

    /**
     * Get goals by priority
     */
    public List<Goal> getGoalsByPriority(Long userId, Goal.GoalPriority priority) {
        return goalRepository.findByUserIdAndPriority(userId, priority);
    }

    /**
     * Get all goals for user
     */
    public List<Goal> getAllGoals(Long userId) {
        return goalRepository.findByUserId(userId);
    }

    /**
     * Get goal statistics for user
     */
    public Map<String, Object> getGoalStatistics(Long userId) {
        Map<String, Object> stats = new HashMap<>();

        long activeCount = goalRepository.countByUserIdAndStatus(userId, Goal.GoalStatus.ACTIVE);
        long completedCount = goalRepository.countByUserIdAndStatus(userId, Goal.GoalStatus.COMPLETED);
        long failedCount = goalRepository.countByUserIdAndStatus(userId, Goal.GoalStatus.FAILED);
        long pausedCount = goalRepository.countByUserIdAndStatus(userId, Goal.GoalStatus.PAUSED);

        stats.put("active", activeCount);
        stats.put("completed", completedCount);
        stats.put("failed", failedCount);
        stats.put("paused", pausedCount);
        stats.put("total", activeCount + completedCount + failedCount + pausedCount);

        // Calculate completion rate
        long totalFinished = completedCount + failedCount;
        double completionRate = totalFinished > 0 ? (double) completedCount / totalFinished * 100 : 0;
        stats.put("completionRate", completionRate);

        return stats;
    }

    /**
     * Get high-priority goals that need attention
     */
    public List<Goal> getHighPriorityGoals(Long userId) {
        return goalRepository.findByUserIdAndPriority(userId, Goal.GoalPriority.CRITICAL)
                .stream()
                .filter(g -> g.getStatus() == Goal.GoalStatus.ACTIVE)
                .collect(Collectors.toList());
    }

    /**
     * Add subtask to goal
     */
    public void addSubtaskToGoal(Long userId, Long goalId, Long subtaskId) {
        Goal goal = goalRepository.findByIdAndUserId(goalId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Goal not found"));

        String currentSubtasks = goal.getSubtaskIds() != null ? goal.getSubtaskIds() : "";
        if (currentSubtasks.isEmpty()) {
            goal.setSubtaskIds(subtaskId.toString());
        } else {
            goal.setSubtaskIds(currentSubtasks + "," + subtaskId);
        }

        goalRepository.save(goal);
    }

    /**
     * Set goal dependency
     */
    public void addGoalDependency(Long userId, Long goalId, Long dependencyGoalId) {
        Goal goal = goalRepository.findByIdAndUserId(goalId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Goal not found"));

        String currentDeps = goal.getDependencyGoalIds() != null ? goal.getDependencyGoalIds() : "";
        if (currentDeps.isEmpty()) {
            goal.setDependencyGoalIds(dependencyGoalId.toString());
        } else {
            goal.setDependencyGoalIds(currentDeps + "," + dependencyGoalId);
        }

        goalRepository.save(goal);
    }

    /**
     * Check if goal dependencies are met
     */
    public boolean areDependenciesMet(Long userId, Long goalId) {
        Goal goal = goalRepository.findByIdAndUserId(goalId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Goal not found"));

        if (goal.getDependencyGoalIds() == null || goal.getDependencyGoalIds().isEmpty()) {
            return true;
        }

        String[] depIds = goal.getDependencyGoalIds().split(",");
        for (String depId : depIds) {
            Optional<Goal> depGoal = goalRepository.findById(Long.parseLong(depId.trim()));
            if (depGoal.isEmpty() || depGoal.get().getStatus() != Goal.GoalStatus.COMPLETED) {
                return false;
            }
        }

        return true;
    }

    /**
     * Get the goal repository (for package-internal use)
     */
    public GoalRepository getGoalRepository() {
        return goalRepository;
    }
}
