package Future.Jarvis.metacognition.model;

import java.time.LocalDateTime;
import java.util.List;

public record FailureRecoveryPlan(
        boolean recoveryRequired,
        String dominantFailureType,
        List<RecoveryAction> actions,
        String rationale,
        LocalDateTime generatedAt
) {}
