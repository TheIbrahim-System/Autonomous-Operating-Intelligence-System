package Future.Jarvis.world.model;

import java.util.List;

public record WorldPrediction(
        String predictionId,
        String predictedAction,
        String horizon,
        double confidence,
        String rationale,
        String estimatedRisk,
        List<String> evidence
) {}
