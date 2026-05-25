package Future.Jarvis.embodied;

import Future.Jarvis.embodied.model.EmbodiedExecutionReport;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class EmbodiedMemorySystem {

    private final Map<Long, Deque<EmbodiedExecutionReport>> executionHistory = new ConcurrentHashMap<>();
    private static final int MAX_HISTORY = 150;

    public void store(Long userId, EmbodiedExecutionReport report) {
        Deque<EmbodiedExecutionReport> history = executionHistory.computeIfAbsent(userId, ignored -> new ArrayDeque<>());
        synchronized (history) {
            history.addLast(report);
            while (history.size() > MAX_HISTORY) {
                history.removeFirst();
            }
        }
    }

    public EmbodiedExecutionReport latest(Long userId) {
        Deque<EmbodiedExecutionReport> history = executionHistory.get(userId);
        if (history == null) {
            return null;
        }
        synchronized (history) {
            return history.peekLast();
        }
    }

    public List<EmbodiedExecutionReport> history(Long userId, int limit) {
        Deque<EmbodiedExecutionReport> history = executionHistory.get(userId);
        if (history == null) {
            return List.of();
        }
        synchronized (history) {
            List<EmbodiedExecutionReport> copy = new ArrayList<>(history);
            Collections.reverse(copy);
            return copy.stream().limit(Math.max(1, limit)).toList();
        }
    }

    public Map<String, Object> diagnostics(Long userId) {
        Deque<EmbodiedExecutionReport> history = executionHistory.get(userId);
        int size = history == null ? 0 : history.size();
        return Map.of(
                "historySize", size,
                "maxHistory", MAX_HISTORY
        );
    }

    public Set<Long> activeUsers() {
        return Set.copyOf(executionHistory.keySet());
    }
}
