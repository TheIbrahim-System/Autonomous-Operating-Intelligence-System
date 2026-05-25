package Future.Jarvis.eval.memory.advanced;

import Future.Jarvis.eval.core.ScoringUtils;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Standalone scoring for a single retrieval against a ground-truth query.
 *
 * Used by:
 *   - {@code MemoryEvaluator} for graded eval cases
 *   - The hallucination detector to compute "evidenceConfidence"
 *   - Telemetry to track memory quality on production traffic via shadow tests
 */
@Component
public class MemoryQualityScorer {

    public Score score(String query, List<MemoryDocument> retrieved, Set<String> relevantIds) {
        if (retrieved == null) retrieved = List.of();
        if (relevantIds == null) relevantIds = Set.of();

        List<String> retrievedIds = retrieved.stream().map(MemoryDocument::id).toList();
        double precision = precision(retrievedIds, relevantIds);
        double recall = recall(retrievedIds, relevantIds);
        double mrr = mrr(retrievedIds, relevantIds);
        double f1 = (precision + recall == 0) ? 0 : 2 * precision * recall / (precision + recall);

        double avgRelevance = 0;
        if (!retrieved.isEmpty()) {
            double s = 0;
            for (MemoryDocument d : retrieved) s += ScoringUtils.jaccard(query, d.text());
            avgRelevance = s / retrieved.size();
        }

        // Confidence is grounded in concrete signals, not self-report.
        double confidence;
        if (retrieved.isEmpty()) confidence = 0.0;
        else if (relevantIds.isEmpty()) confidence = avgRelevance;
        else confidence = (f1 * 0.7) + (avgRelevance * 0.3);

        return new Score(precision, recall, mrr, f1, avgRelevance, confidence);
    }

    private double precision(List<String> retrieved, Set<String> relevant) {
        if (retrieved.isEmpty()) return 0.0;
        long hits = retrieved.stream().filter(relevant::contains).count();
        return (double) hits / retrieved.size();
    }

    private double recall(List<String> retrieved, Set<String> relevant) {
        if (relevant.isEmpty()) return 1.0;
        Set<String> got = new HashSet<>(retrieved);
        long hits = relevant.stream().filter(got::contains).count();
        return (double) hits / relevant.size();
    }

    private double mrr(List<String> retrieved, Set<String> relevant) {
        if (relevant.isEmpty()) return 1.0;
        for (int i = 0; i < retrieved.size(); i++) {
            if (relevant.contains(retrieved.get(i))) return 1.0 / (i + 1.0);
        }
        return 0.0;
    }

    public record Score(double precision, double recall, double mrr, double f1,
                        double averageRelevance, double confidence) {}
}
