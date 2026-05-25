package Future.Jarvis.embodied.adapters;

import java.util.Map;

public record AdapterExecutionResult(
        boolean success,
        String status,
        long latencyMs,
        Map<String, Object> metadata
) {}
