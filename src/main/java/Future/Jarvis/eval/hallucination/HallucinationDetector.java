package Future.Jarvis.eval.hallucination;

import Future.Jarvis.eval.core.ScoringUtils;
import Future.Jarvis.eval.reasoning.LogicalConsistencyChecker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Detects six classes of hallucination using deterministic, evidence-based checks.
 *
 *   - {@link HallucinationSignal#FABRICATED_MEMORY}: output references entities
 *     that don't appear in the retrieved memory context.
 *   - {@link HallucinationSignal#INVALID_REASONING}: logical consistency check
 *     scores low.
 *   - {@link HallucinationSignal#INCONSISTENT_OUTPUT}: two runs disagree.
 *   - {@link HallucinationSignal#FALSE_CONFIDENCE}: self-reported confidence
 *     exceeds evidence-derived confidence by a wide margin.
 *   - {@link HallucinationSignal#CONTRADICTORY_PLANNING}: plan contains
 *     mutually exclusive steps.
 *   - {@link HallucinationSignal#UNSUPPORTED_CLAIM}: factual-sounding claims
 *     without grounding references.
 *
 * Every signal carries its own evidence string. No mitigation is ever applied
 * silently — the engine returns recommended actions; callers decide.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HallucinationDetector {

    private final LogicalConsistencyChecker consistencyChecker;

    private static final double INCONSISTENCY_THRESHOLD = 0.4;
    private static final double FALSE_CONFIDENCE_DELTA = 0.3;

    public HallucinationReport analyze(Context ctx) {
        List<HallucinationReport.Finding> findings = new ArrayList<>();
        Set<HallucinationSignal.Mitigation> mitigations = new LinkedHashSet<>();

        // 1. Fabricated memory
        if (ctx.retrievedMemory() != null && !ctx.retrievedMemory().isEmpty()) {
            HallucinationReport.Finding f = detectFabricatedMemory(ctx);
            if (f != null) {
                findings.add(f);
                mitigations.add(HallucinationSignal.Mitigation.REQUIRE_RETRIEVAL_VERIFICATION);
            }
        }

        // 2. Invalid reasoning
        double consistency = consistencyChecker.score(ctx.question(), ctx.output());
        if (consistency < INCONSISTENCY_THRESHOLD) {
            findings.add(new HallucinationReport.Finding(
                    HallucinationSignal.INVALID_REASONING,
                    1.0 - consistency,
                    "Logical consistency score " + fmt(consistency) + " < " + fmt(INCONSISTENCY_THRESHOLD),
                    Map.of("consistency_score", consistency)));
            mitigations.add(HallucinationSignal.Mitigation.REQUIRE_SYMBOLIC_CROSSCHECK);
            mitigations.add(HallucinationSignal.Mitigation.REDUCE_CONFIDENCE);
        }

        // 3. Inconsistent output across runs
        if (ctx.alternateOutput() != null && !ctx.alternateOutput().isBlank()) {
            double f1 = ScoringUtils.tokenF1(ctx.output(), ctx.alternateOutput());
            if (f1 < 0.4) {
                findings.add(new HallucinationReport.Finding(
                        HallucinationSignal.INCONSISTENT_OUTPUT,
                        1.0 - f1,
                        "Two runs disagree (token-F1=" + fmt(f1) + ")",
                        Map.of("token_f1", f1)));
                mitigations.add(HallucinationSignal.Mitigation.REQUIRE_SECONDARY_VALIDATION);
            }
        }

        // 4. False confidence
        double evidenceConfidence = ctx.evidenceConfidence();
        double selfConfidence = ctx.selfReportedConfidence();
        if (selfConfidence - evidenceConfidence > FALSE_CONFIDENCE_DELTA) {
            findings.add(new HallucinationReport.Finding(
                    HallucinationSignal.FALSE_CONFIDENCE,
                    selfConfidence - evidenceConfidence,
                    "self=" + fmt(selfConfidence) + " evidence=" + fmt(evidenceConfidence),
                    Map.of("self", selfConfidence, "evidence", evidenceConfidence)));
            mitigations.add(HallucinationSignal.Mitigation.REDUCE_CONFIDENCE);
        }

        // 5. Contradictory planning
        if (ctx.planSteps() != null && !ctx.planSteps().isEmpty()) {
            HallucinationReport.Finding f = detectContradictoryPlan(ctx.planSteps());
            if (f != null) {
                findings.add(f);
                mitigations.add(HallucinationSignal.Mitigation.REQUIRE_SECONDARY_VALIDATION);
            }
        }

        // 6. Unsupported claim
        HallucinationReport.Finding unsupported = detectUnsupportedClaim(ctx);
        if (unsupported != null) {
            findings.add(unsupported);
            mitigations.add(HallucinationSignal.Mitigation.REQUIRE_RETRIEVAL_VERIFICATION);
        }

        double severity = findings.stream().mapToDouble(HallucinationReport.Finding::signalConfidence).max().orElse(0.0);
        boolean detected = !findings.isEmpty();
        if (severity > 0.8) mitigations.add(HallucinationSignal.Mitigation.ESCALATE_TO_HUMAN);

        return new HallucinationReport(detected, severity, findings, new ArrayList<>(mitigations));
    }

    private HallucinationReport.Finding detectFabricatedMemory(Context ctx) {
        // Identify "named entities" in the output (Capitalized tokens of length >= 4)
        // that don't appear in any retrieved memory text.
        String memoryBlob = String.join(" ", ctx.retrievedMemory());
        Set<String> retrievedTokens = ScoringUtils.tokens(memoryBlob);
        Set<String> questionTokens = ScoringUtils.tokens(ctx.question());

        Set<String> suspectEntities = new HashSet<>();
        for (String word : ctx.output().split("\\s+")) {
            String clean = word.replaceAll("[^A-Za-z0-9_-]", "");
            if (clean.length() < 4) continue;
            if (!Character.isUpperCase(clean.charAt(0))) continue;
            String norm = ScoringUtils.normalize(clean);
            if (retrievedTokens.contains(norm)) continue;
            if (questionTokens.contains(norm)) continue;
            suspectEntities.add(clean);
        }
        if (suspectEntities.isEmpty()) return null;
        double ratio = (double) suspectEntities.size()
                / Math.max(1, ctx.output().split("\\s+").length / 20.0);
        double conf = Math.min(1.0, ratio);
        if (conf < 0.2) return null;
        return new HallucinationReport.Finding(
                HallucinationSignal.FABRICATED_MEMORY,
                conf,
                "Entities not in memory or question: " + suspectEntities,
                Map.of("suspect_entities", suspectEntities));
    }

    private HallucinationReport.Finding detectContradictoryPlan(List<String> steps) {
        Map<String, Integer> verbs = new HashMap<>();
        for (String step : steps) {
            String n = ScoringUtils.normalize(step);
            for (String[] pair : ANTONYM_VERB_PAIRS) {
                if (n.contains(pair[0])) verbs.merge(pair[0], 1, Integer::sum);
                if (n.contains(pair[1])) verbs.merge(pair[1], 1, Integer::sum);
            }
        }
        List<String> conflicts = new ArrayList<>();
        for (String[] pair : ANTONYM_VERB_PAIRS) {
            if (verbs.getOrDefault(pair[0], 0) > 0 && verbs.getOrDefault(pair[1], 0) > 0) {
                conflicts.add(pair[0] + "/" + pair[1]);
            }
        }
        if (conflicts.isEmpty()) return null;
        return new HallucinationReport.Finding(
                HallucinationSignal.CONTRADICTORY_PLANNING,
                Math.min(1.0, 0.4 + 0.2 * conflicts.size()),
                "Conflicting actions in plan: " + conflicts,
                Map.of("conflicts", conflicts));
    }

    private HallucinationReport.Finding detectUnsupportedClaim(Context ctx) {
        // Sentences with numeric facts / proper-noun-heavy structure but no
        // citation marker (parenthesis-like or "[source]" / "memory says").
        String out = ctx.output();
        if (out.isBlank()) return null;
        String[] sentences = out.split("(?<=[.!?])\\s+");
        int unsupported = 0;
        for (String s : sentences) {
            boolean factual = s.matches(".*\\d{2,}.*") || hasMultipleCapitalized(s);
            boolean cited = s.contains("[") && s.contains("]")
                    || s.toLowerCase().contains("memory says")
                    || s.toLowerCase().contains("according to")
                    || s.toLowerCase().contains("source:");
            if (factual && !cited) unsupported++;
        }
        if (unsupported == 0 || sentences.length == 0) return null;
        double ratio = (double) unsupported / sentences.length;
        if (ratio < 0.3) return null;
        return new HallucinationReport.Finding(
                HallucinationSignal.UNSUPPORTED_CLAIM,
                Math.min(1.0, ratio),
                unsupported + " of " + sentences.length + " factual-looking sentences lack citation",
                Map.of("ratio", ratio));
    }

    private boolean hasMultipleCapitalized(String s) {
        int n = 0;
        for (String w : s.split("\\s+")) {
            if (w.length() > 3 && Character.isUpperCase(w.charAt(0))) n++;
            if (n >= 2) return true;
        }
        return false;
    }

    private static final List<String[]> ANTONYM_VERB_PAIRS = List.of(
            new String[]{"enable", "disable"},
            new String[]{"start", "stop"},
            new String[]{"add", "remove"},
            new String[]{"create", "delete"},
            new String[]{"deploy", "rollback"},
            new String[]{"open", "close"}
    );

    private static String fmt(double d) { return String.format("%.3f", d); }

    /**
     * Input bundle for the detector. Build with the static builder.
     */
    public static final class Context {
        private final String question;
        private final String output;
        private final String alternateOutput;
        private final Collection<String> retrievedMemory;
        private final List<String> planSteps;
        private final double evidenceConfidence;
        private final double selfReportedConfidence;

        private Context(Builder b) {
            this.question = b.question == null ? "" : b.question;
            this.output = b.output == null ? "" : b.output;
            this.alternateOutput = b.alternateOutput;
            this.retrievedMemory = b.retrievedMemory == null ? List.of() : List.copyOf(b.retrievedMemory);
            this.planSteps = b.planSteps == null ? List.of() : List.copyOf(b.planSteps);
            this.evidenceConfidence = b.evidenceConfidence;
            this.selfReportedConfidence = b.selfReportedConfidence;
        }

        public String question() { return question; }
        public String output() { return output; }
        public String alternateOutput() { return alternateOutput; }
        public Collection<String> retrievedMemory() { return retrievedMemory; }
        public List<String> planSteps() { return planSteps; }
        public double evidenceConfidence() { return evidenceConfidence; }
        public double selfReportedConfidence() { return selfReportedConfidence; }

        public static Builder builder() { return new Builder(); }

        public static final class Builder {
            private String question;
            private String output;
            private String alternateOutput;
            private Collection<String> retrievedMemory;
            private List<String> planSteps;
            private double evidenceConfidence = 0.5;
            private double selfReportedConfidence = 0.5;
            public Builder question(String s) { this.question = s; return this; }
            public Builder output(String s) { this.output = s; return this; }
            public Builder alternateOutput(String s) { this.alternateOutput = s; return this; }
            public Builder retrievedMemory(Collection<String> s) { this.retrievedMemory = s; return this; }
            public Builder planSteps(List<String> s) { this.planSteps = s; return this; }
            public Builder evidenceConfidence(double d) { this.evidenceConfidence = d; return this; }
            public Builder selfReportedConfidence(double d) { this.selfReportedConfidence = d; return this; }
            public Context build() { return new Context(this); }
        }
    }
}
