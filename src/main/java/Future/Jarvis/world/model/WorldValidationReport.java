package Future.Jarvis.world.model;

import java.util.List;

public record WorldValidationReport(
        boolean accepted,
        double confidenceScore,
        List<String> warnings,
        List<String> contradictions
) {}
