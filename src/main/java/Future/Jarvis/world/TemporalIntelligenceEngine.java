package Future.Jarvis.world;

import Future.Jarvis.entities.CognitiveEvent;
import Future.Jarvis.entities.EnvironmentalEvent;
import Future.Jarvis.entities.Goal;
import Future.Jarvis.world.model.TemporalEvent;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class TemporalIntelligenceEngine {

    public List<TemporalEvent> buildTimeline(List<Goal> goals,
                                             List<CognitiveEvent> cognitiveEvents,
                                             List<EnvironmentalEvent> environmentalEvents) {
        List<TemporalEvent> timeline = new ArrayList<>();

        for (Goal goal : goals) {
            timeline.add(new TemporalEvent(
                    "goal-" + goal.getId() + "-created",
                    goal.getCreatedAt(),
                    "GOAL_CREATED",
                    goal.getObjective(),
                    toPriority(goal.getPriority().name()),
                    Map.of("goalId", goal.getId(), "status", goal.getStatus().name())));

            if (goal.getLastExecutedAt() != null) {
                timeline.add(new TemporalEvent(
                        "goal-" + goal.getId() + "-executed",
                        goal.getLastExecutedAt(),
                        "GOAL_EXECUTED",
                        goal.getObjective(),
                        toPriority(goal.getPriority().name()),
                        Map.of("goalId", goal.getId(), "progress", goal.getProgressPercentage())));
            }
        }

        for (CognitiveEvent event : cognitiveEvents) {
            timeline.add(new TemporalEvent(
                    "cognitive-" + event.getId(),
                    event.getCreatedAt(),
                    event.getEventType().name(),
                    event.getEventName(),
                    event.getPriority(),
                    Map.of("source", event.getSourceEntity(), "processed", event.getProcessed())));
        }

        for (EnvironmentalEvent event : environmentalEvents) {
            timeline.add(new TemporalEvent(
                    "env-" + event.getId(),
                    event.getEventTimestamp(),
                    event.getEventType(),
                    event.getSourceApplication() != null ? event.getSourceApplication() : "unknown_app",
                    normalizeIntensity(event.getIntensity()),
                    Map.of("immediate", event.getRequiresImmediateAttention(), "processed", event.getProcessingCompleted())));
        }

        return timeline.stream()
                .sorted(Comparator.comparing(TemporalEvent::timestamp))
                .collect(Collectors.toList());
    }

    public Map<String, Object> analyzeTemporalPatterns(List<TemporalEvent> timeline) {
        Map<String, Object> output = new HashMap<>();
        output.put("eventCount", timeline.size());
        output.put("recurringEventTypes", detectRecurringEventTypes(timeline));
        output.put("peakHours", detectPeakHours(timeline));
        output.put("weekendIntensity", weekendIntensity(timeline));
        output.put("nightActivityDetected", hasNightActivity(timeline));
        return output;
    }

    private List<String> detectRecurringEventTypes(List<TemporalEvent> timeline) {
        Map<String, Long> counts = timeline.stream()
                .collect(Collectors.groupingBy(TemporalEvent::eventType, Collectors.counting()));
        return counts.entrySet().stream()
                .filter(e -> e.getValue() >= 3)
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(Map.Entry::getKey)
                .limit(5)
                .toList();
    }

    private List<Integer> detectPeakHours(List<TemporalEvent> timeline) {
        Map<Integer, Long> byHour = timeline.stream()
                .collect(Collectors.groupingBy(e -> e.timestamp().getHour(), Collectors.counting()));
        return byHour.entrySet().stream()
                .sorted(Map.Entry.<Integer, Long>comparingByValue().reversed())
                .map(Map.Entry::getKey)
                .limit(3)
                .toList();
    }

    private double weekendIntensity(List<TemporalEvent> timeline) {
        long weekend = timeline.stream()
                .filter(e -> isWeekend(e.timestamp()))
                .count();
        if (timeline.isEmpty()) {
            return 0.0;
        }
        return (double) weekend / timeline.size();
    }

    private boolean hasNightActivity(List<TemporalEvent> timeline) {
        LocalTime start = LocalTime.of(22, 0);
        LocalTime end = LocalTime.of(3, 0);
        return timeline.stream().anyMatch(e -> {
            LocalTime time = e.timestamp().toLocalTime();
            return time.isAfter(start) || time.isBefore(end);
        });
    }

    private boolean isWeekend(LocalDateTime dateTime) {
        DayOfWeek day = dateTime.getDayOfWeek();
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    }

    private int toPriority(String priority) {
        return switch (priority) {
            case "CRITICAL" -> 5;
            case "HIGH" -> 4;
            case "MEDIUM" -> 3;
            case "LOW" -> 2;
            default -> 1;
        };
    }

    private int normalizeIntensity(Double intensity) {
        if (intensity == null) {
            return 2;
        }
        return (int) Math.max(1, Math.min(5, Math.round(intensity * 5)));
    }
}
