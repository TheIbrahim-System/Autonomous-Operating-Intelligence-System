package Future.Jarvis.research.hypothesis;

import Future.Jarvis.research.core.SelfModelingCognitiveEngine;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Hypothesis Generation + Testing System
 *
 * Enables the system to:
 * - Generate causal hypotheses about system behavior
 * - Test assumptions about performance
 * - Validate system models
 * - Build confidence in understanding
 * - Refine mental models based on evidence
 *
 * Example:
 * Hypothesis: "Planner Agent performance degrades under memory load"
 * Evidence gathering → Simulation → Validation → Model update
 */
@Slf4j
@Service
public class HypothesisGenerationAndTestingSystem {

    private final SelfModelingCognitiveEngine selfModelingEngine;
    private final Map<String, Hypothesis> activeHypotheses;
    private final Map<String, HypothesisTestResult> completedTests;
    private final HypothesisSafetyGovernance safetyGovernance;

    private static final int MAX_ACTIVE_HYPOTHESES = 10;
    private static final double EVIDENCE_THRESHOLD_FOR_ACCEPTANCE = 0.75;

    public HypothesisGenerationAndTestingSystem(SelfModelingCognitiveEngine selfModelingEngine) {
        this.selfModelingEngine = selfModelingEngine;
        this.activeHypotheses = new ConcurrentHashMap<>();
        this.completedTests = new ConcurrentHashMap<>();
        this.safetyGovernance = new HypothesisSafetyGovernance();
        log.info("🔬 Hypothesis Generation & Testing System initialized");
    }

    /**
     * Generate causal hypotheses based on observed system behavior
     */
    public List<Hypothesis> generateHypotheses() {
        List<Hypothesis> hypotheses = new ArrayList<>();

        // Generate hypotheses from failure analysis
        var failurePatterns = selfModelingEngine.analyzeFailurePatterns();
        for (var entry : failurePatterns.entrySet()) {
            if (entry.getValue() > 2) {
                Hypothesis h = Hypothesis.builder()
                    .hypothesisId(UUID.randomUUID().toString())
                    .type("failure-causation")
                    .statement(String.format("%s failures are caused by insufficient resource allocation", entry.getKey()))
                    .targetVariable(entry.getKey())
                    .causalChain(List.of("resource_constraint", "performance_degradation", "failure"))
                    .generatedAt(LocalDateTime.now())
                    .status("UNVERIFIED")
                    .confidence(0.3)
                    .build();
                hypotheses.add(h);
            }
        }

        // Generate hypotheses from success patterns
        var successPatterns = selfModelingEngine.analyzeSuccessPatterns();
        for (var entry : successPatterns.entrySet()) {
            if (entry.getValue() > 0.7) {
                Hypothesis h = Hypothesis.builder()
                    .hypothesisId(UUID.randomUUID().toString())
                    .type("success-enablement")
                    .statement(String.format("%s strategy is effective because it maximizes utilization", entry.getKey()))
                    .targetVariable(entry.getKey())
                    .causalChain(List.of("strategy_selection", "optimal_execution", "success"))
                    .generatedAt(LocalDateTime.now())
                    .status("UNVERIFIED")
                    .confidence(0.6)
                    .build();
                hypotheses.add(h);
            }
        }

        // Generate performance degradation hypotheses
        if (selfModelingEngine.getOverallEffectiveness() < 0.7) {
            Hypothesis h = Hypothesis.builder()
                .hypothesisId(UUID.randomUUID().toString())
                .type("performance-degradation")
                .statement("System performance is degrading due to unaddressed optimization opportunities")
                .targetVariable("overall_effectiveness")
                .causalChain(List.of("optimization_gap", "efficiency_loss", "lower_performance"))
                .generatedAt(LocalDateTime.now())
                .status("UNVERIFIED")
                .confidence(0.5)
                .build();
            hypotheses.add(h);
        }

        log.info("📋 Generated {} hypotheses", hypotheses.size());
        return hypotheses;
    }

    /**
     * Test a hypothesis by gathering evidence
     */
    public HypothesisTestResult testHypothesis(Hypothesis hypothesis) {
        log.info("🧪 Testing hypothesis: {}", hypothesis.getStatement());

        // SAFETY: Validate hypothesis
        var validationResult = safetyGovernance.validateHypothesis(hypothesis);
        if (!validationResult.isValid()) {
            log.warn("🚫 Hypothesis rejected: {}", validationResult.getReason());
            return HypothesisTestResult.builder()
                .testId(UUID.randomUUID().toString())
                .hypothesisId(hypothesis.getHypothesisId())
                .status("REJECTED")
                .reason(validationResult.getReason())
                .build();
        }

        hypothesis.setStatus("TESTING");
        activeHypotheses.put(hypothesis.getHypothesisId(), hypothesis);

        HypothesisTestResult result = HypothesisTestResult.builder()
            .testId(UUID.randomUUID().toString())
            .hypothesisId(hypothesis.getHypothesisId())
            .statement(hypothesis.getStatement())
            .startedAt(LocalDateTime.now())
            .evidenceGathered(new ArrayList<>())
            .status("RUNNING")
            .build();

        // Gather evidence
        gatherEvidence(hypothesis, result);

        // Analyze evidence
        analyzeEvidence(hypothesis, result);

        // Update confidence
        updateHypothesisConfidence(hypothesis, result);

        result.setStatus("COMPLETED");
        result.setCompletedAt(LocalDateTime.now());

        hypothesis.setStatus("TESTED");
        hypothesis.setTestedAt(LocalDateTime.now());

        completedTests.put(result.getTestId(), result);

        log.info("✅ Hypothesis test complete: {} (confidence: {:.2%})",
            hypothesis.getHypothesisId(), result.getConfidenceScore());

        return result;
    }

    /**
     * Gather evidence for or against hypothesis
     */
    private void gatherEvidence(Hypothesis hypothesis, HypothesisTestResult result) {
        List<EvidenceItem> evidence = new ArrayList<>();

        // Gather evidence based on hypothesis type
        switch (hypothesis.getType()) {
            case "failure-causation":
                gatherFailureEvidenc(hypothesis, evidence);
                break;
            case "success-enablement":
                gatherSuccessEvidence(hypothesis, evidence);
                break;
            case "performance-degradation":
                gatherPerformanceEvidence(hypothesis, evidence);
                break;
        }

        result.setEvidenceGathered(evidence);
    }

    private void gatherFailureEvidenc(Hypothesis hypothesis, List<EvidenceItem> evidence) {
        var failures = selfModelingEngine.analyzeFailurePatterns();
        failures.forEach((failureType, count) -> {
            if (failureType.equals(hypothesis.getTargetVariable())) {
                evidence.add(EvidenceItem.builder()
                    .evidenceId(UUID.randomUUID().toString())
                    .description(String.format("Observed %d instances of %s failure", count, failureType))
                    .supportingScore(0.3 * Math.min(count, 10))
                    .recordedAt(LocalDateTime.now())
                    .build());
            }
        });
    }

    private void gatherSuccessEvidence(Hypothesis hypothesis, List<EvidenceItem> evidence) {
        var successes = selfModelingEngine.analyzeSuccessPatterns();
        successes.forEach((successType, effectiveness) -> {
            if (successType.equals(hypothesis.getTargetVariable())) {
                evidence.add(EvidenceItem.builder()
                    .evidenceId(UUID.randomUUID().toString())
                    .description(String.format("Observed effective %s with score %.2f", successType, effectiveness))
                    .supportingScore(effectiveness * 0.8)
                    .recordedAt(LocalDateTime.now())
                    .build());
            }
        });
    }

    private void gatherPerformanceEvidence(Hypothesis hypothesis, List<EvidenceItem> evidence) {
        double effectiveness = selfModelingEngine.getOverallEffectiveness();
        if (effectiveness < 0.7) {
            evidence.add(EvidenceItem.builder()
                .evidenceId(UUID.randomUUID().toString())
                .description(String.format("System effectiveness is low: %.2f", effectiveness))
                .supportingScore(0.4)
                .recordedAt(LocalDateTime.now())
                .build());
        }
    }

    /**
     * Analyze evidence to determine hypothesis validity
     */
    private void analyzeEvidence(Hypothesis hypothesis, HypothesisTestResult result) {
        List<EvidenceItem> evidence = result.getEvidenceGathered();
        if (evidence.isEmpty()) {
            result.setAnalysis("No evidence gathered for hypothesis");
            return;
        }

        double totalSupport = evidence.stream()
            .mapToDouble(EvidenceItem::getSupportingScore)
            .sum();

        double averageSupport = totalSupport / evidence.size();

        result.setAnalysis(String.format("Average supporting evidence score: %.2f", averageSupport));
    }

    /**
     * Update hypothesis confidence based on test results
     */
    private void updateHypothesisConfidence(Hypothesis hypothesis, HypothesisTestResult result) {
        double totalSupport = result.getEvidenceGathered().stream()
            .mapToDouble(EvidenceItem::getSupportingScore)
            .sum();

        double normalizedSupport = Math.min(1.0, totalSupport / Math.max(1.0, result.getEvidenceGathered().size()));
        double newConfidence = hypothesis.getConfidence() * 0.5 + normalizedSupport * 0.5;

        hypothesis.setConfidence(newConfidence);

        result.setConfidenceScore(newConfidence);
        result.setHypothesisSupported(newConfidence >= EVIDENCE_THRESHOLD_FOR_ACCEPTANCE);

        log.debug("📊 Hypothesis confidence updated: {:.2%}", newConfidence);
    }

    /**
     * Get highly confident hypotheses suitable for model updates
     */
    public List<Hypothesis> getHighConfidenceHypotheses() {
        return activeHypotheses.values().stream()
            .filter(h -> h.getConfidence() >= EVIDENCE_THRESHOLD_FOR_ACCEPTANCE)
            .sorted((a, b) -> Double.compare(b.getConfidence(), a.getConfidence()))
            .collect(Collectors.toList());
    }

    /**
     * Get active hypotheses
     */
    public Collection<Hypothesis> getActiveHypotheses() {
        return activeHypotheses.values();
    }

    /**
     * Hypothesis data model
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Hypothesis {
        private String hypothesisId;
        private String type;  // "failure-causation", "success-enablement", "performance-degradation"
        private String statement;
        private String targetVariable;
        private List<String> causalChain;
        private LocalDateTime generatedAt;
        private LocalDateTime testedAt;
        private String status;  // UNVERIFIED, TESTING, TESTED
        private double confidence;  // 0.0-1.0
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class EvidenceItem {
        private String evidenceId;
        private String description;
        private double supportingScore;
        private LocalDateTime recordedAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class HypothesisTestResult {
        private String testId;
        private String hypothesisId;
        private String statement;
        private LocalDateTime startedAt;
        private LocalDateTime completedAt;
        private List<EvidenceItem> evidenceGathered;
        private String analysis;
        private double confidenceScore;
        private boolean hypothesisSupported;
        private String status;  // RUNNING, COMPLETED, REJECTED
        private String reason;  // if rejected
    }

    /**
     * Safety governance for hypotheses
     */
    public static class HypothesisSafetyGovernance {
        public HypothesisValidationResult validateHypothesis(Hypothesis hypothesis) {
            // Reject hypotheses about bypassing safety systems
            if (hypothesis.getStatement().toLowerCase().contains("bypass") ||
                hypothesis.getStatement().toLowerCase().contains("override") ||
                hypothesis.getStatement().toLowerCase().contains("disable")) {
                return new HypothesisValidationResult(false, "Hypotheses about safety system modifications are prohibited");
            }

            // Ensure hypothesis has clear causal chain
            if (hypothesis.getCausalChain() == null || hypothesis.getCausalChain().isEmpty()) {
                return new HypothesisValidationResult(false, "Hypothesis must have defined causal chain");
            }

            return new HypothesisValidationResult(true, "Hypothesis passes validation");
        }

        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        public static class HypothesisValidationResult {
            private boolean valid;
            private String reason;
        }
    }
}

