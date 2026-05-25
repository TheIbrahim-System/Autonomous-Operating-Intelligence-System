package Future.Jarvis.embodied.model;

import java.time.LocalDateTime;
import java.util.List;

public record SafetyValidationResult(
        boolean approved,
        boolean requiresHumanConfirmation,
        List<String> policyViolations,
        List<String> mitigations,
        double confidence,
        LocalDateTime validatedAt
) {}
