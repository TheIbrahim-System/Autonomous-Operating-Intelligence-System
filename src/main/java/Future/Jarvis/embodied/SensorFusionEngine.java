package Future.Jarvis.embodied;

import Future.Jarvis.embodied.model.SensorReading;
import Future.Jarvis.embodied.model.UnifiedEmbodiedPerceptionState;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class SensorFusionEngine {

    private final Map<Long, Deque<SensorReading>> bufferedReadings = new ConcurrentHashMap<>();
    private static final int MAX_READINGS_PER_USER = 250;
    private static final int MAX_FUSION_WINDOW = 80;

    public void ingest(Long userId, SensorReading reading) {
        Deque<SensorReading> queue = bufferedReadings.computeIfAbsent(userId, ignored -> new ArrayDeque<>());
        synchronized (queue) {
            queue.addLast(reading);
            while (queue.size() > MAX_READINGS_PER_USER) {
                queue.removeFirst();
            }
        }
    }

    public UnifiedEmbodiedPerceptionState buildUnifiedState(Long userId) {
        Deque<SensorReading> queue = bufferedReadings.computeIfAbsent(userId, ignored -> new ArrayDeque<>());
        List<SensorReading> fusionWindow;
        synchronized (queue) {
            List<SensorReading> all = new ArrayList<>(queue);
            Collections.reverse(all);
            fusionWindow = all.stream().limit(MAX_FUSION_WINDOW).toList();
        }

        if (fusionWindow.isEmpty()) {
            return new UnifiedEmbodiedPerceptionState(
                    "fusion-empty",
                    List.of(),
                    List.of("No sensor input available"),
                    0.35,
                    0,
                    LocalDateTime.now()
            );
        }

        List<String> anomalies = detectAnomalies(fusionWindow);
        double confidence = fusionWindow.stream()
                .mapToDouble(SensorReading::confidence)
                .average()
                .orElse(0.4);

        long latency = estimateLatencyMs(fusionWindow);
        return new UnifiedEmbodiedPerceptionState(
                "fusion-" + userId + "-" + System.nanoTime(),
                fusionWindow,
                anomalies,
                clamp(confidence - Math.min(0.2, anomalies.size() * 0.03)),
                latency,
                LocalDateTime.now()
        );
    }

    public Map<String, Object> diagnostics(Long userId) {
        Deque<SensorReading> queue = bufferedReadings.get(userId);
        int size = queue == null ? 0 : queue.size();
        return Map.of(
                "bufferedReadings", size,
                "maxPerUser", MAX_READINGS_PER_USER,
                "maxFusionWindow", MAX_FUSION_WINDOW
        );
    }

    private List<String> detectAnomalies(List<SensorReading> readings) {
        List<String> anomalies = new ArrayList<>();
        long lowConfidenceCount = readings.stream().filter(r -> r.confidence() < 0.35).count();
        if (lowConfidenceCount > Math.max(3, readings.size() / 4)) {
            anomalies.add("High low-confidence sensor ratio");
        }

        boolean stale = readings.stream().allMatch(r ->
                Duration.between(r.capturedAt(), LocalDateTime.now()).toSeconds() > 120);
        if (stale) {
            anomalies.add("Sensor readings stale for over 120 seconds");
        }

        long depthSensors = readings.stream().filter(r -> "depth".equalsIgnoreCase(r.sensorType())).count();
        long visionSensors = readings.stream().filter(r -> "vision".equalsIgnoreCase(r.sensorType())).count();
        if (visionSensors > 0 && depthSensors == 0) {
            anomalies.add("Depth sensor stream missing while vision stream is active");
        }
        return anomalies;
    }

    private long estimateLatencyMs(List<SensorReading> readings) {
        LocalDateTime now = LocalDateTime.now();
        return (long) readings.stream()
                .mapToLong(reading -> Math.max(0, Duration.between(reading.capturedAt(), now).toMillis()))
                .average()
                .orElse(0);
    }

    private double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
