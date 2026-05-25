package Future.Jarvis.research.experimentation;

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
 * Cognitive Experimentation Framework
 *
 * Enables controlled cognitive experiments:
 * - Alternative reasoning strategies
 * - Planning variations
 * - Memory heuristics
 * - Agent coordination strategies
 * - Prompt engineering experiments
 *
 * Experimental Lifecycle:
 * Hypothesis → Simulation → Benchmarking → Safety Validation → Controlled Deployment → Monitoring
 */
@Slf4j
@Service
public class CognitiveExperimentationFramework {

    private final Map<String, CognitiveExperiment> activeExperiments;
    private final Map<String, ExperimentResult> completedExperiments;
    private final ExperimentationSafetyGovernance safetyGovernance;

    private static final int MAX_CONCURRENT_EXPERIMENTS = 5;
    private static final long EXPERIMENT_TIMEOUT_MS = 3600000;  // 1 hour

    public CognitiveExperimentationFramework() {
        this.activeExperiments = new ConcurrentHashMap<>();
        this.completedExperiments = new ConcurrentHashMap<>();
        this.safetyGovernance = new ExperimentationSafetyGovernance();
        log.info("🧪 Cognitive Experimentation Framework initialized");
    }

    /**
     * Design a new cognitive experiment
     */
    public CognitiveExperiment designExperiment(String hypothesis, String experimentType,
                                               Map<String, Object> parameters) {
        log.info("📊 Designing experiment: {}", experimentType);

        CognitiveExperiment experiment = CognitiveExperiment.builder()
            .experimentId(UUID.randomUUID().toString())
            .hypothesis(hypothesis)
            .type(experimentType)
            .parameters(new HashMap<>(parameters))
            .status("DESIGNED")
            .createdAt(LocalDateTime.now())
            .controlGroup(new ArrayList<>())
            .treatmentGroup(new ArrayList<>())
            .expectedOutcome(generateExpectedOutcome(experimentType))
            .isolationLevel("SANDBOXED")
            .build();

        log.debug("✅ Experiment designed: {}", experiment.getExperimentId());
        return experiment;
    }

    /**
     * Start an experiment
     */
    public ExperimentExecutionResult startExperiment(CognitiveExperiment experiment) {
        // SAFETY: Check concurrent experiment limit
        if (activeExperiments.size() >= MAX_CONCURRENT_EXPERIMENTS) {
            log.warn("⚠️ Maximum concurrent experiments reached: {}", MAX_CONCURRENT_EXPERIMENTS);
            return ExperimentExecutionResult.builder()
                .status("REJECTED")
                .message("Too many concurrent experiments")
                .build();
        }

        // SAFETY: Validate experiment
        var validationResult = safetyGovernance.validateExperiment(experiment);
        if (!validationResult.isValid()) {
            log.warn("🚫 Experiment rejected: {}", validationResult.getReason());
            return ExperimentExecutionResult.builder()
                .status("REJECTED")
                .message(validationResult.getReason())
                .build();
        }

        log.info("🚀 Starting experiment: {}", experiment.getExperimentId());

        experiment.setStatus("RUNNING");
        experiment.setStartedAt(LocalDateTime.now());
        activeExperiments.put(experiment.getExperimentId(), experiment);

        return ExperimentExecutionResult.builder()
            .experimentId(experiment.getExperimentId())
            .status("RUNNING")
            .startedAt(LocalDateTime.now())
            .message("Experiment started")
            .build();
    }

    /**
     * Record observations from an experiment
     */
    public void recordObservation(String experimentId, String observation, double value) {
        CognitiveExperiment experiment = activeExperiments.get(experimentId);
        if (experiment == null) {
            log.warn("⚠️ Experiment not found: {}", experimentId);
            return;
        }

        ExperimentObservation obs = ExperimentObservation.builder()
            .observationId(UUID.randomUUID().toString())
            .description(observation)
            .value(value)
            .recordedAt(LocalDateTime.now())
            .build();

        experiment.getObservations().add(obs);
        log.debug("📝 Recorded observation: {}", observation);
    }

    /**
     * Complete an experiment and generate results
     */
    public ExperimentResult completeExperiment(String experimentId) {
        CognitiveExperiment experiment = activeExperiments.remove(experimentId);
        if (experiment == null) {
            log.warn("⚠️ Experiment not found: {}", experimentId);
            return null;
        }

        log.info("🏁 Completing experiment: {}", experimentId);

        experiment.setStatus("COMPLETED");
        experiment.setCompletedAt(LocalDateTime.now());

        // Generate result
        ExperimentResult result = ExperimentResult.builder()
            .resultId(UUID.randomUUID().toString())
            .experimentId(experimentId)
            .hypothesis(experiment.getHypothesis())
            .conclusion(analyzeExperimentalData(experiment))
            .supportedHypothesis(validateHypothesis(experiment))
            .confidenceScore(calculateConfidence(experiment))
            .observations(new ArrayList<>(experiment.getObservations()))
            .completedAt(LocalDateTime.now())
            .recommendations(generateRecommendations(experiment))
            .build();

        completedExperiments.put(result.getResultId(), result);

        log.info("✅ Experiment completed: {}", experimentId);
        return result;
    }

    /**
     * Analyze experimental data and draw conclusions
     */
    private String analyzeExperimentalData(CognitiveExperiment experiment) {
        if (experiment.getObservations().isEmpty()) {
            return "No observations recorded";
        }

        double average = experiment.getObservations().stream()
            .mapToDouble(ExperimentObservation::getValue)
            .average()
            .orElse(0.0);

        double expectedOutcome = Double.parseDouble(experiment.getExpectedOutcome().split(":")[1].trim());

        if (average > expectedOutcome * 1.1) {
            return String.format("Hypothesis strongly supported: observed %.2f vs expected %.2f", average, expectedOutcome);
        } else if (average > expectedOutcome * 0.9) {
            return String.format("Hypothesis moderately supported: observed %.2f vs expected %.2f", average, expectedOutcome);
        } else {
            return String.format("Hypothesis not supported: observed %.2f vs expected %.2f", average, expectedOutcome);
        }
    }

    /**
     * Validate if hypothesis was supported
     */
    private boolean validateHypothesis(CognitiveExperiment experiment) {
        if (experiment.getObservations().isEmpty()) {
            return false;
        }

        double average = experiment.getObservations().stream()
            .mapToDouble(ExperimentObservation::getValue)
            .average()
            .orElse(0.0);

        double expectedOutcome = Double.parseDouble(experiment.getExpectedOutcome().split(":")[1].trim());
        return average > expectedOutcome * 0.85;
    }

    /**
     * Calculate confidence in experimental results
     */
    private double calculateConfidence(CognitiveExperiment experiment) {
        int sampleSize = experiment.getObservations().size();
        if (sampleSize < 10) return 0.5;
        if (sampleSize < 30) return 0.75;
        return 0.95;
    }

    /**
     * Generate recommendations based on experimental results
     */
    private List<String> generateRecommendations(CognitiveExperiment experiment) {
        List<String> recommendations = new ArrayList<>();

        if (validateHypothesis(experiment)) {
            recommendations.add("Hypothesis supported - consider adopting this cognitive pattern");
            recommendations.add("Run additional confirmation experiments with different parameters");
        } else {
            recommendations.add("Hypothesis not supported - investigate alternative approaches");
            recommendations.add("Collect more data points for statistical confidence");
        }

        return recommendations;
    }

    /**
     * Generate expected outcome for experiment type
     */
    private String generateExpectedOutcome(String experimentType) {
        return switch (experimentType) {
            case "reasoning-strategy" -> "Expected improvement: 0.15";
            case "planning-optimization" -> "Expected improvement: 0.20";
            case "memory-heuristic" -> "Expected improvement: 0.10";
            case "agent-coordination" -> "Expected improvement: 0.25";
            case "prompt-engineering" -> "Expected improvement: 0.18";
            default -> "Expected improvement: 0.15";
        };
    }

    /**
     * Get active experiments
     */
    public Collection<CognitiveExperiment> getActiveExperiments() {
        return activeExperiments.values();
    }

    /**
     * Get completed experiments
     */
    public Collection<ExperimentResult> getCompletedExperiments() {
        return completedExperiments.values();
    }

    /**
     * CognitiveExperiment data model
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CognitiveExperiment {
        private String experimentId;
        private String hypothesis;
        private String type;
        private Map<String, Object> parameters;
        private String status;  // DESIGNED, RUNNING, COMPLETED
        private LocalDateTime createdAt;
        private LocalDateTime startedAt;
        private LocalDateTime completedAt;
        private List<String> controlGroup;
        private List<String> treatmentGroup;
        private List<ExperimentObservation> observations = new ArrayList<>();
        private String expectedOutcome;
        private String isolationLevel;  // SANDBOXED, ISOLATED, MONITORED
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ExperimentObservation {
        private String observationId;
        private String description;
        private double value;
        private LocalDateTime recordedAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ExperimentExecutionResult {
        private String experimentId;
        private String status;
        private LocalDateTime startedAt;
        private String message;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ExperimentResult {
        private String resultId;
        private String experimentId;
        private String hypothesis;
        private String conclusion;
        private boolean supportedHypothesis;
        private double confidenceScore;
        private List<ExperimentObservation> observations;
        private LocalDateTime completedAt;
        private List<String> recommendations;
    }

    /**
     * Safety governance for experiments
     */
    public static class ExperimentationSafetyGovernance {
        public ExperimentValidationResult validateExperiment(CognitiveExperiment experiment) {
            // Check for prohibited experiment types
            if (experiment.getType().contains("uncontrolled") ||
                experiment.getType().contains("unsafe") ||
                experiment.getType().contains("unrestricted")) {
                return new ExperimentValidationResult(false, "Experiment type is prohibited");
            }

            // Check for proper isolation
            if (!experiment.getIsolationLevel().equals("SANDBOXED") &&
                !experiment.getIsolationLevel().equals("ISOLATED")) {
                return new ExperimentValidationResult(false, "Experiment must be properly isolated");
            }

            return new ExperimentValidationResult(true, "Experiment passes validation");
        }

        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        public static class ExperimentValidationResult {
            private boolean valid;
            private String reason;
        }
    }
}


