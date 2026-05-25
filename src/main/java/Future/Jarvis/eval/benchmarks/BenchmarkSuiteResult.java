package Future.Jarvis.eval.benchmarks;

import Future.Jarvis.eval.core.EvalReport;

import java.util.Map;

public final class BenchmarkSuiteResult {

    private final Map<String, EvalReport> reports;

    public BenchmarkSuiteResult(Map<String, EvalReport> reports) {
        this.reports = Map.copyOf(reports);
    }

    public Map<String, EvalReport> reports() { return reports; }

    public EvalReport get(String family) { return reports.get(family); }

    /** Mean of family-level overall scores. */
    public double aggregateScore() {
        if (reports.isEmpty()) return 0.0;
        double s = 0;
        int n = 0;
        for (EvalReport r : reports.values()) {
            if (r == null) continue;
            s += r.overallScore();
            n++;
        }
        return n == 0 ? 0.0 : s / n;
    }
}
