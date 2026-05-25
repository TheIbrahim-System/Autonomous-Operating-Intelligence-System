package Future.Jarvis.metacognition;

import Future.Jarvis.repositories.CognitiveEventRepository;
import Future.Jarvis.repositories.GoalRepository;
import Future.Jarvis.repositories.MultimodalContextRepository;
import Future.Jarvis.repositories.TaskRepository;
import Future.Jarvis.world.WorldModelEngine;
import Future.Jarvis.metacognition.model.CognitiveHealthStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CognitiveHealthMonitoringService {

    private final WorldModelEngine worldModelEngine;
    private final GoalRepository goalRepository;
    private final TaskRepository taskRepository;
    private final CognitiveEventRepository cognitiveEventRepository;
    private final MultimodalContextRepository multimodalContextRepository;

    public CognitiveHealthStatus monitor(Long userId) {
        var world = worldModelEngine.getCurrentSnapshot(userId);
        Map<String, Object> ws = world.getWorldState();

        double cognitiveLoad = toDouble(ws.get("cognitiveLoad"));
        double eventQueuePressure = Math.min(1.0, toDouble(ws.get("unprocessedEventsCount")) / 30.0);
        double worldComplexity = Math.min(1.0, (world.getEntityCount() + world.getRelationshipCount()) / 3000.0);

        int activeGoals = goalRepository.findByUserId(userId).size();
        int pendingTasks = (int) taskRepository.findByUserId(userId).stream().filter(t -> !t.isCompleted()).count();
        int recentContextCount = multimodalContextRepository.findContextsSince(
                String.valueOf(userId), LocalDateTime.now().minusHours(6)).size();

        double memoryPressure = Math.min(1.0, (activeGoals + pendingTasks) / 40.0);
        double perceptionLatencyRisk = recentContextCount == 0 ? 0.6 : Math.max(0.1, 0.6 - (recentContextCount / 30.0));
        double agentUtilization = Math.min(1.0, (activeGoals / 10.0) + (eventQueuePressure * 0.3));
        int planningRecursionDepth = Math.max(1, Math.min(8, activeGoals / 2 + 1));

        boolean runawayRisk = cognitiveLoad > 0.9 || worldComplexity > 0.9 || planningRecursionDepth >= 8;
        boolean reflectionLoopRisk = eventQueuePressure > 0.8 && toInt(ws.get("stalledGoalsCount")) > 3;

        Map<String, Object> indicators = new HashMap<>();
        indicators.put("activeGoals", activeGoals);
        indicators.put("pendingTasks", pendingTasks);
        indicators.put("recentContexts6h", recentContextCount);
        indicators.put("rawUnprocessedEvents", cognitiveEventRepository.countByUserIdAndProcessedFalse(userId));

        return new CognitiveHealthStatus(
                cognitiveLoad,
                eventQueuePressure,
                agentUtilization,
                memoryPressure,
                worldComplexity,
                perceptionLatencyRisk,
                planningRecursionDepth,
                runawayRisk,
                reflectionLoopRisk,
                indicators,
                LocalDateTime.now()
        );
    }

    private double toDouble(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        return 0.0;
    }

    private int toInt(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        return 0;
    }
}
