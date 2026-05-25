package Future.Jarvis.metacognition.model;

import java.time.LocalDateTime;
import java.util.List;

public record OrchestrationRecommendation(
        int recommendedParallelism,
        String delegationPattern,
        List<String> preferredAgentRoles,
        String rationale,
        LocalDateTime generatedAt
) {}
