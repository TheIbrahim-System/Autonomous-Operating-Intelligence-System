package Future.Jarvis.metacognition.model;

import java.time.LocalDateTime;

public record CognitiveQualityScorecard(
        double reasoningQuality,
        double memoryRetrievalQuality,
        double planningEfficiency,
        double executionSuccess,
        double predictionReliability,
        double perceptionConfidence,
        double collaborationQuality,
        double overallConfidence,
        double uncertaintyEstimate,
        String qualityTrend,
        LocalDateTime generatedAt
) {}
