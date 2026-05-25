package Future.Jarvis.research.core;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Represents the system's self-model of its own cognitive capabilities,
 * limitations, and performance characteristics.
 *
 * This is the foundation for the recursive self-improvement system.
 * It allows the cognitive engine to understand its own strengths,
 * weaknesses, and optimization opportunities.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CognitiveSelfModel {

    // === Identity ===
    private String systemId;
    private String version;
    private LocalDateTime createdAt;
    private LocalDateTime lastUpdatedAt;

    // === Capability Awareness ===
    private Map<String, Double> capabilityScores;  // reasoning style -> effectiveness (0.0-1.0)
    private Map<String, Double> confidenceLevels;  // domain -> confidence
    private Map<String, Double> uncertaintyRegions;  // task type -> uncertainty

    // === Performance Metrics ===
    private double averagePlanningQuality;
    private double averagePerceptionAccuracy;
    private double averageReasoningDepth;
    private double averageResponseLatency;
    private int totalCognitiveEvents;
    private int failureCount;
    private int successCount;

    // === Reasoning Style Distribution ===
    private Map<String, Integer> reasoningStyleUsage;  // style -> count
    private Map<String, Double> reasoningStyleEffectiveness;  // style -> avg effectiveness

    // === Optimization History ===
    private List<CognitiveOptimizationRecord> optimizationHistory;
    private List<FailurePattern> recentFailurePatterns;
    private List<SuccessPattern> recentSuccessPatterns;

    // === Limitation Recognition ===
    private Set<String> knownWeaknesses;
    private Set<String> riskDomains;
    private Set<String> unexploredAreas;

    // === Resource Usage ===
    private double memoryUtilization;
    private double computationalLoad;
    private double tokenUsageRate;
    private long totalTokensUsed;

    /**
     * Records an optimization that was successfully applied
     */
    public void recordSuccessfulOptimization(CognitiveOptimizationRecord record) {
        if (optimizationHistory == null) {
            optimizationHistory = new ArrayList<>();
        }
        optimizationHistory.add(record);
        this.lastUpdatedAt = LocalDateTime.now();
    }

    /**
     * Records a failure pattern for analysis
     */
    public void recordFailurePattern(FailurePattern pattern) {
        if (recentFailurePatterns == null) {
            recentFailurePatterns = new ArrayList<>();
        }
        recentFailurePatterns.add(pattern);
        failureCount++;
        this.lastUpdatedAt = LocalDateTime.now();
    }

    /**
     * Records a success pattern for learning
     */
    public void recordSuccessPattern(SuccessPattern pattern) {
        if (recentSuccessPatterns == null) {
            recentSuccessPatterns = new ArrayList<>();
        }
        recentSuccessPatterns.add(pattern);
        successCount++;
        this.lastUpdatedAt = LocalDateTime.now();
    }

    /**
     * Calculates overall system effectiveness (0.0-1.0)
     */
    public double calculateOverallEffectiveness() {
        if (successCount == 0 && failureCount == 0) {
            return 0.5;  // unknown
        }
        int total = successCount + failureCount;
        return (double) successCount / total;
    }

    /**
     * Identifies highest-impact optimization opportunities
     */
    public List<String> identifyOptimizationOpportunities() {
        List<String> opportunities = new ArrayList<>();

        if (recentFailurePatterns != null) {
            Map<String, Integer> patternFrequency = new HashMap<>();
            for (FailurePattern pattern : recentFailurePatterns) {
                patternFrequency.merge(pattern.getFailureType(), 1, Integer::sum);
            }
            patternFrequency.entrySet().stream()
                .filter(e -> e.getValue() > 2)  // patterns that repeat
                .map(Map.Entry::getKey)
                .forEach(opportunities::add);
        }

        if (knownWeaknesses != null) {
            opportunities.addAll(knownWeaknesses);
        }

        return opportunities;
    }

    /**
     * Represents a cognitive optimization that was attempted
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CognitiveOptimizationRecord {
        private String optimizationId;
        private String optimizationType;  // e.g., "prompt-engineering", "agent-tuning"
        private String description;
        private LocalDateTime appliedAt;
        private double expectedImprovement;  // 0.0-1.0
        private double actualImprovement;
        private int trialsCount;
        private int successfulTrials;
        private boolean isActive;
        private String rollbackInstructions;
    }

    /**
     * Represents a failure pattern detected in system behavior
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class FailurePattern {
        private String patternId;
        private String failureType;
        private String description;
        private LocalDateTime detectedAt;
        private int occurrenceCount;
        private double severity;  // 0.0-1.0
        private List<String> affectedComponents;
        private String rootCauseHypothesis;
        private List<String> proposedMitigations;
    }

    /**
     * Represents a success pattern discovered through successful execution
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SuccessPattern {
        private String patternId;
        private String successType;
        private String description;
        private LocalDateTime discoveredAt;
        private int occurrenceCount;
        private double effectivenessScore;  // 0.0-1.0
        private List<String> keyFactors;
        private String generalizable;  // description of how pattern can be generalized
    }
}

