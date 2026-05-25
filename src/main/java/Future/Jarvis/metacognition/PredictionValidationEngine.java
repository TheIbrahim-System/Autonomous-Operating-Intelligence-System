package Future.Jarvis.metacognition;

import Future.Jarvis.metacognition.model.PredictionValidationResult;
import Future.Jarvis.world.model.WorldPrediction;
import Future.Jarvis.world.model.WorldStateSnapshot;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PredictionValidationEngine {

    private final Map<Long, Deque<Boolean>> predictionOutcomes = new ConcurrentHashMap<>();
    private final Map<Long, Deque<Double>> calibrationGaps = new ConcurrentHashMap<>();
    private static final int MAX_HISTORY = 200;

    public PredictionValidationResult validate(Long userId, WorldStateSnapshot snapshot) {
        List<WorldPrediction> predictions = snapshot.getPredictions();
        if (predictions.isEmpty()) {
            return new PredictionValidationResult(0.5, 0.5, sampleSize(userId), trend(userId), LocalDateTime.now());
        }

        int activeGoals = toInt(snapshot.getWorldState().get("activeGoalsCount"));
        int pendingTasks = toInt(snapshot.getWorldState().get("pendingTasksCount"));
        int unprocessedEvents = toInt(snapshot.getWorldState().get("unprocessedEventsCount"));

        for (WorldPrediction prediction : predictions) {
            boolean matched = evaluatePrediction(prediction, activeGoals, pendingTasks, unprocessedEvents);
            double observedProbability = matched ? 1.0 : 0.0;
            double gap = Math.abs(prediction.confidence() - observedProbability);
            record(userId, matched, gap);
        }

        return new PredictionValidationResult(
                accuracy(userId),
                calibrationGap(userId),
                sampleSize(userId),
                trend(userId),
                LocalDateTime.now()
        );
    }

    private boolean evaluatePrediction(WorldPrediction prediction, int activeGoals, int pendingTasks, int unprocessedEvents) {
        String action = prediction.predictedAction().toLowerCase(Locale.ROOT);
        if (action.contains("pending high-priority tasks")) {
            return activeGoals > 0 || pendingTasks > 0;
        }
        if (action.contains("backlog")) {
            return unprocessedEvents > 8;
        }
        if (action.contains("degrade")) {
            return unprocessedEvents > 12;
        }
        if (action.contains("night")) {
            return true;
        }
        return prediction.confidence() >= 0.5;
    }

    private void record(Long userId, boolean matched, double calibrationGap) {
        Deque<Boolean> outcomes = predictionOutcomes.computeIfAbsent(userId, ignored -> new ArrayDeque<>());
        synchronized (outcomes) {
            outcomes.addLast(matched);
            while (outcomes.size() > MAX_HISTORY) {
                outcomes.removeFirst();
            }
        }

        Deque<Double> gaps = calibrationGaps.computeIfAbsent(userId, ignored -> new ArrayDeque<>());
        synchronized (gaps) {
            gaps.addLast(calibrationGap);
            while (gaps.size() > MAX_HISTORY) {
                gaps.removeFirst();
            }
        }
    }

    private double accuracy(Long userId) {
        Deque<Boolean> outcomes = predictionOutcomes.get(userId);
        if (outcomes == null || outcomes.isEmpty()) {
            return 0.5;
        }
        synchronized (outcomes) {
            long correct = outcomes.stream().filter(Boolean::booleanValue).count();
            return (double) correct / outcomes.size();
        }
    }

    private double calibrationGap(Long userId) {
        Deque<Double> gaps = calibrationGaps.get(userId);
        if (gaps == null || gaps.isEmpty()) {
            return 0.5;
        }
        synchronized (gaps) {
            return gaps.stream().mapToDouble(Double::doubleValue).average().orElse(0.5);
        }
    }

    private int sampleSize(Long userId) {
        Deque<Boolean> outcomes = predictionOutcomes.get(userId);
        return outcomes == null ? 0 : outcomes.size();
    }

    private String trend(Long userId) {
        Deque<Boolean> outcomes = predictionOutcomes.get(userId);
        if (outcomes == null || outcomes.size() < 10) {
            return "INSUFFICIENT_DATA";
        }
        List<Boolean> values;
        synchronized (outcomes) {
            values = new ArrayList<>(outcomes);
        }
        int split = values.size() / 2;
        double firstHalf = values.subList(0, split).stream().filter(Boolean::booleanValue).count() / (double) split;
        double secondHalf = values.subList(split, values.size()).stream().filter(Boolean::booleanValue).count() / (double) (values.size() - split);
        if (secondHalf - firstHalf > 0.08) {
            return "IMPROVING";
        }
        if (firstHalf - secondHalf > 0.08) {
            return "DEGRADING";
        }
        return "STABLE";
    }

    private int toInt(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        return 0;
    }
}
