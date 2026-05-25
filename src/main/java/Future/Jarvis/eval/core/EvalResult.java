package Future.Jarvis.eval.core;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Result of running a single {@link EvalCase}. All fields are derived from
 * real execution — no field may be populated by self-report from the model
 * being evaluated. The grader writes these.
 */
public final class EvalResult {

    private final String caseId;
    private final String category;
    private final String actualOutput;
    private final boolean passed;
    /** Score in [0.0, 1.0]. 1.0 = perfect, 0.0 = wrong. */
    private final double score;
    /** Confidence the grader has in its own grade, in [0.0, 1.0]. */
    private final double graderConfidence;
    private final long latencyMillis;
    private final List<String> failedChecks;
    private final List<String> passedChecks;
    private final Map<String, Object> details;
    private final String error;

    public EvalResult(String caseId,
                      String category,
                      String actualOutput,
                      boolean passed,
                      double score,
                      double graderConfidence,
                      long latencyMillis,
                      List<String> failedChecks,
                      List<String> passedChecks,
                      Map<String, Object> details,
                      String error) {
        this.caseId = Objects.requireNonNull(caseId, "caseId");
        this.category = Objects.requireNonNull(category, "category");
        this.actualOutput = actualOutput == null ? "" : actualOutput;
        this.passed = passed;
        this.score = clamp(score);
        this.graderConfidence = clamp(graderConfidence);
        this.latencyMillis = Math.max(0, latencyMillis);
        this.failedChecks = failedChecks == null ? List.of() : List.copyOf(failedChecks);
        this.passedChecks = passedChecks == null ? List.of() : List.copyOf(passedChecks);
        this.details = details == null ? Map.of() : Map.copyOf(details);
        this.error = error;
    }

    private static double clamp(double v) {
        if (Double.isNaN(v)) return 0.0;
        if (v < 0.0) return 0.0;
        if (v > 1.0) return 1.0;
        return v;
    }

    public String caseId() { return caseId; }
    public String category() { return category; }
    public String actualOutput() { return actualOutput; }
    public boolean passed() { return passed; }
    public double score() { return score; }
    public double graderConfidence() { return graderConfidence; }
    public long latencyMillis() { return latencyMillis; }
    public List<String> failedChecks() { return failedChecks; }
    public List<String> passedChecks() { return passedChecks; }
    public Map<String, Object> details() { return details; }
    public String error() { return error; }
    public boolean hasError() { return error != null && !error.isBlank(); }
}
