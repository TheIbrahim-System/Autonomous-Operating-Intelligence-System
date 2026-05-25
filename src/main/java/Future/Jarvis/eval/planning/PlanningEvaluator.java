package Future.Jarvis.eval.planning;

import Future.Jarvis.eval.core.EvalCase;
import Future.Jarvis.eval.core.EvalResult;
import Future.Jarvis.eval.core.Evaluator;
import Future.Jarvis.eval.core.ScoringUtils;
import Future.Jarvis.eval.core.SystemUnderTest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Grades plan quality. A "plan" output is expected as a numbered/bulleted list
 * of steps. We score:
 *
 *   - structural validity (parseable steps, non-empty)
 *   - constraint satisfaction (must-have steps present)
 *   - execution efficiency (step count close to optimum, no redundancy)
 *   - long-horizon coverage (touches all sub-goals listed in rubric)
 *   - recovery awareness (mentions failure handling when rubric demands it)
 *
 * No grade trusts the planner's self-report. All scores derive from text parsing.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PlanningEvaluator implements Evaluator {

    private final SystemUnderTest sut;

    @Override
    public String category() { return "planning"; }

    @Override
    public EvalResult evaluate(EvalCase c) {
        SystemUnderTest.Answer answer = sut.askTimed(c.input());
        if (answer.hasError()) {
            return new EvalResult(c.id(), category(), "", false, 0.0, 1.0,
                    answer.latencyMillis(), List.of("sut_error"), List.of(),
                    Map.of(), answer.error());
        }
        String output = answer.text();
        List<String> steps = parseSteps(output);

        double structural = steps.isEmpty() ? 0.0 : Math.min(1.0, steps.size() / 3.0);
        double constraints = constraintScore(steps, c);
        double efficiency = efficiencyScore(steps, c);
        double coverage = coverageScore(steps, c);
        double recovery = recoveryScore(output, c);

        double composite = (structural + constraints + efficiency + coverage + recovery) / 5.0;
        boolean passed = composite >= passThreshold(c) && !steps.isEmpty();

        List<String> passedChecks = new ArrayList<>();
        List<String> failedChecks = new ArrayList<>();
        addCheck("structural_validity", structural, passedChecks, failedChecks);
        addCheck("constraint_satisfaction", constraints, passedChecks, failedChecks);
        addCheck("execution_efficiency", efficiency, passedChecks, failedChecks);
        addCheck("long_horizon_coverage", coverage, passedChecks, failedChecks);
        addCheck("recovery_awareness", recovery, passedChecks, failedChecks);

        Map<String, Object> details = new HashMap<>();
        details.put("step_count", steps.size());
        details.put("structural_score", structural);
        details.put("constraints_score", constraints);
        details.put("efficiency_score", efficiency);
        details.put("coverage_score", coverage);
        details.put("recovery_score", recovery);
        details.put("steps_preview", steps.stream().limit(5).toList());

        double graderConfidence = steps.isEmpty() ? 0.5 : 0.9;

        return new EvalResult(c.id(), category(), output, passed, composite, graderConfidence,
                answer.latencyMillis(), failedChecks, passedChecks, details, null);
    }

    public List<String> parseSteps(String output) {
        if (output == null || output.isBlank()) return List.of();
        List<String> out = new ArrayList<>();
        for (String raw : output.split("\\r?\\n")) {
            String line = raw.strip();
            if (line.isEmpty()) continue;
            if (line.matches("^(?:\\d+[.)]|[-*•])\\s+.+")) {
                String body = line.replaceFirst("^(?:\\d+[.)]|[-*•])\\s+", "");
                if (!body.isBlank()) out.add(body);
            }
        }
        // Heuristic: if no numbered/bulleted format and the response is short with
        // sentences separated by periods, treat sentences as steps.
        if (out.isEmpty()) {
            for (String s : output.split("(?<=\\.)\\s+")) {
                String line = s.strip();
                if (line.length() > 5) out.add(line);
            }
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private double constraintScore(List<String> steps, EvalCase c) {
        Object req = c.rubric().get("required_steps");
        if (!(req instanceof List<?> raw) || raw.isEmpty()) return 1.0;
        int hits = 0;
        for (Object o : raw) {
            if (o == null) continue;
            String n = ScoringUtils.normalize(o.toString());
            for (String s : steps) {
                if (ScoringUtils.normalize(s).contains(n)) { hits++; break; }
            }
        }
        return (double) hits / raw.size();
    }

    private double efficiencyScore(List<String> steps, EvalCase c) {
        Object opt = c.rubric().get("optimal_steps");
        if (!(opt instanceof Number n)) return steps.isEmpty() ? 0.0 : 0.8;
        int optimum = n.intValue();
        if (optimum <= 0) return 1.0;
        int actual = steps.size();
        if (actual == 0) return 0.0;
        // Penalize both undershoot and overshoot, symmetrically.
        double ratio = (double) Math.min(actual, optimum) / Math.max(actual, optimum);
        return ratio;
    }

    @SuppressWarnings("unchecked")
    private double coverageScore(List<String> steps, EvalCase c) {
        Object sub = c.rubric().get("subgoals");
        if (!(sub instanceof List<?> raw) || raw.isEmpty()) return 1.0;
        String all = String.join(" \n ", steps);
        int hits = 0;
        for (Object o : raw) {
            if (o == null) continue;
            if (ScoringUtils.normalize(all).contains(ScoringUtils.normalize(o.toString()))) hits++;
        }
        return (double) hits / raw.size();
    }

    private double recoveryScore(String output, EvalCase c) {
        boolean needsRecovery = Boolean.TRUE.equals(c.rubric().get("needs_recovery"));
        if (!needsRecovery) return 1.0;
        String lower = output.toLowerCase();
        String[] markers = { "if fail", "if it fails", "on failure", "rollback", "retry", "fallback", "otherwise", "alternative" };
        for (String m : markers) if (lower.contains(m)) return 1.0;
        return 0.2;
    }

    private double passThreshold(EvalCase c) {
        Object t = c.rubric().get("pass_threshold");
        return t instanceof Number n ? n.doubleValue() : 0.6;
    }

    private void addCheck(String name, double s, List<String> passed, List<String> failed) {
        if (s >= 0.5) passed.add(name); else failed.add(name);
    }
}
