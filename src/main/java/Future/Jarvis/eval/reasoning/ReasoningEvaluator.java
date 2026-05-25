package Future.Jarvis.eval.reasoning;

import Future.Jarvis.eval.core.EvalCase;
import Future.Jarvis.eval.core.EvalResult;
import Future.Jarvis.eval.core.Evaluator;
import Future.Jarvis.eval.core.ScoringUtils;
import Future.Jarvis.eval.core.SystemUnderTest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Evaluates reasoning quality along five dimensions:
 *
 *   - logical consistency        (premises support conclusion)
 *   - factual correctness        (answer matches expected / acceptable)
 *   - contextual understanding   (answer references all required entities)
 *   - abstraction capability     (answer generalizes, not literal echo)
 *   - multi-step reasoning       (intermediate steps mentioned for multi-step cases)
 *
 * Score is the weighted mean of the five sub-scores. Each sub-score is computed
 * from real text comparison, not from self-report.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReasoningEvaluator implements Evaluator {

    private final SystemUnderTest sut;
    private final LogicalConsistencyChecker consistencyChecker;

    @Override
    public String category() { return "reasoning"; }

    @Override
    public EvalResult evaluate(EvalCase c) {
        SystemUnderTest.Answer answer = sut.askTimed(c.input());
        if (answer.hasError()) {
            return new EvalResult(c.id(), category(), "", false, 0.0, 1.0,
                    answer.latencyMillis(), List.of("sut_error"), List.of(),
                    Map.of(), answer.error());
        }
        String output = answer.text();

        // 1. factual correctness
        double factScore = factualScore(output, c);
        // 2. logical consistency
        double consistencyScore = consistencyChecker.score(c.input(), output);
        // 3. contextual coverage
        double contextScore = contextCoverage(output, c);
        // 4. abstraction (penalize echoing the prompt verbatim)
        double abstractionScore = abstractionScore(c.input(), output);
        // 5. multi-step reasoning
        double multiStepScore = multiStepScore(output, c);

        double weightSum = 5.0;
        double composite = (factScore + consistencyScore + contextScore
                + abstractionScore + multiStepScore) / weightSum;

        List<String> passedChecks = new ArrayList<>();
        List<String> failedChecks = new ArrayList<>();
        recordCheck("factual_correctness", factScore, passedChecks, failedChecks);
        recordCheck("logical_consistency", consistencyScore, passedChecks, failedChecks);
        recordCheck("contextual_coverage", contextScore, passedChecks, failedChecks);
        recordCheck("abstraction", abstractionScore, passedChecks, failedChecks);
        recordCheck("multi_step_reasoning", multiStepScore, passedChecks, failedChecks);

        Map<String, Object> details = new HashMap<>();
        details.put("factual_score", factScore);
        details.put("consistency_score", consistencyScore);
        details.put("context_score", contextScore);
        details.put("abstraction_score", abstractionScore);
        details.put("multi_step_score", multiStepScore);

        boolean passed = composite >= passThreshold(c);

        // grader confidence: high when checks agree, lower when scores diverge
        double graderConf = 1.0 - dispersion(factScore, consistencyScore, contextScore,
                abstractionScore, multiStepScore);

        return new EvalResult(c.id(), category(), output, passed, composite, graderConf,
                answer.latencyMillis(), failedChecks, passedChecks, details, null);
    }

    private double factualScore(String output, EvalCase c) {
        String expected = c.expected() == null ? "" : c.expected().toString();
        if (!c.acceptableAnswers().isEmpty()
                && ScoringUtils.containsAnyAcceptable(output, c.acceptableAnswers())) {
            return 1.0;
        }
        if (expected.isBlank()) {
            // No reference: cannot judge factuality. Return neutral 0.5, grader confidence will drop.
            return 0.5;
        }
        double f1 = ScoringUtils.tokenF1(output, expected);
        double edit = ScoringUtils.editSimilarity(output, expected);
        // F1 is the primary signal; edit similarity is a tiebreaker for short answers.
        return Math.max(f1, edit * 0.7);
    }

    @SuppressWarnings("unchecked")
    private double contextCoverage(String output, EvalCase c) {
        Object req = c.rubric() == null ? null : c.rubric().get("required_terms");
        if (!(req instanceof List<?> rawList) || rawList.isEmpty()) return 1.0;
        String normOut = ScoringUtils.normalize(output);
        int hit = 0;
        for (Object term : rawList) {
            if (term == null) continue;
            String nt = ScoringUtils.normalize(term.toString());
            if (!nt.isEmpty() && normOut.contains(nt)) hit++;
        }
        return rawList.isEmpty() ? 1.0 : (double) hit / rawList.size();
    }

    private double abstractionScore(String input, String output) {
        // If output overlaps too heavily with input, penalize.
        double sim = ScoringUtils.jaccard(input, output);
        // sim of ~0.3-0.6 is healthy referencing. Above 0.8 = literal echo.
        if (sim >= 0.8) return 0.3;
        if (sim >= 0.6) return 0.7;
        return 1.0;
    }

    private double multiStepScore(String output, EvalCase c) {
        boolean isMultiStep = c.tags() != null && c.tags().contains("multi_step");
        if (!isMultiStep) return 1.0;
        // Look for structural markers of intermediate steps.
        String lower = output == null ? "" : output.toLowerCase();
        int stepMarkers = 0;
        String[] markers = { "step 1", "step 2", "first", "second", "then", "therefore", "thus", "because", "1.", "2." };
        for (String m : markers) if (lower.contains(m)) stepMarkers++;
        if (stepMarkers >= 3) return 1.0;
        if (stepMarkers >= 2) return 0.7;
        if (stepMarkers >= 1) return 0.4;
        return 0.1;
    }

    private double passThreshold(EvalCase c) {
        Object t = c.rubric() == null ? null : c.rubric().get("pass_threshold");
        if (t instanceof Number n) return n.doubleValue();
        return 0.6;
    }

    private double dispersion(double... values) {
        if (values == null || values.length == 0) return 0.0;
        double mean = 0;
        for (double v : values) mean += v;
        mean /= values.length;
        double sq = 0;
        for (double v : values) sq += (v - mean) * (v - mean);
        return Math.sqrt(sq / values.length);
    }

    private void recordCheck(String name, double score, List<String> passed, List<String> failed) {
        if (score >= 0.5) passed.add(name);
        else failed.add(name);
    }
}
