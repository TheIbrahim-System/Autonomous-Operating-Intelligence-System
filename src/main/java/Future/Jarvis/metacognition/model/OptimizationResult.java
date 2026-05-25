package Future.Jarvis.metacognition.model;

import java.time.LocalDateTime;
import java.util.List;

public record OptimizationResult(
        boolean optimized,
        List<OptimizationAction> actions,
        String summary,
        LocalDateTime optimizedAt
) {}
