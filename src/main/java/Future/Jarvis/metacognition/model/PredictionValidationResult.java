package Future.Jarvis.metacognition.model;

import java.time.LocalDateTime;

public record PredictionValidationResult(
        double accuracy,
        double calibrationGap,
        int sampleSize,
        String trend,
        LocalDateTime validatedAt
) {}
