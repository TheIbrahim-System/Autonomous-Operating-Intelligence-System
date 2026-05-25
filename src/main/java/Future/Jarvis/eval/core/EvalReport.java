package Future.Jarvis.eval.core;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Aggregated report over a set of {@link EvalResult}s.
 *
 * Aggregates are computed from real per-case scores. No aggregate may be set externally.
 */
public final class EvalReport {

    private final String runId;
    private final Instant startedAt;
    private final Instant finishedAt;
    private final List<EvalResult> results;
    private final Map<String, CategorySummary> byCategory;
    private final double overallScore;
    private final double overallPassRate;
    private final long totalLatencyMillis;
    private final long p50LatencyMillis;
    private final long p95LatencyMillis;
    private final int errorCount;

    private EvalReport(String runId,
                       Instant startedAt,
                       Instant finishedAt,
                       List<EvalResult> results,
                       Map<String, CategorySummary> byCategory,
                       double overallScore,
                       double overallPassRate,
                       long totalLatencyMillis,
                       long p50LatencyMillis,
                       long p95LatencyMillis,
                       int errorCount) {
        this.runId = runId;
        this.startedAt = startedAt;
        this.finishedAt = finishedAt;
        this.results = List.copyOf(results);
        this.byCategory = Map.copyOf(byCategory);
        this.overallScore = overallScore;
        this.overallPassRate = overallPassRate;
        this.totalLatencyMillis = totalLatencyMillis;
        this.p50LatencyMillis = p50LatencyMillis;
        this.p95LatencyMillis = p95LatencyMillis;
        this.errorCount = errorCount;
    }

    public static EvalReport from(String runId, Instant startedAt, List<EvalResult> results) {
        Instant finishedAt = Instant.now();
        Map<String, List<EvalResult>> grouped = new LinkedHashMap<>();
        for (EvalResult r : results) {
            grouped.computeIfAbsent(r.category(), k -> new ArrayList<>()).add(r);
        }

        Map<String, CategorySummary> summaries = new LinkedHashMap<>();
        double sumScore = 0.0;
        int passed = 0;
        int errors = 0;
        long total = 0L;
        for (Map.Entry<String, List<EvalResult>> e : grouped.entrySet()) {
            summaries.put(e.getKey(), CategorySummary.from(e.getKey(), e.getValue()));
        }
        for (EvalResult r : results) {
            sumScore += r.score();
            if (r.passed()) passed++;
            if (r.hasError()) errors++;
            total += r.latencyMillis();
        }
        int n = Math.max(1, results.size());

        List<Long> latencies = new ArrayList<>();
        for (EvalResult r : results) latencies.add(r.latencyMillis());
        latencies.sort(Comparator.naturalOrder());
        long p50 = latencies.isEmpty() ? 0 : latencies.get(Math.min(latencies.size() - 1, latencies.size() / 2));
        long p95 = latencies.isEmpty() ? 0 : latencies.get(Math.min(latencies.size() - 1, (int) Math.floor(latencies.size() * 0.95)));

        return new EvalReport(
                runId,
                startedAt,
                finishedAt,
                results,
                summaries,
                sumScore / n,
                (double) passed / n,
                total,
                p50,
                p95,
                errors
        );
    }

    public String runId() { return runId; }
    public Instant startedAt() { return startedAt; }
    public Instant finishedAt() { return finishedAt; }
    public List<EvalResult> results() { return results; }
    public Map<String, CategorySummary> byCategory() { return byCategory; }
    public double overallScore() { return overallScore; }
    public double overallPassRate() { return overallPassRate; }
    public long totalLatencyMillis() { return totalLatencyMillis; }
    public long p50LatencyMillis() { return p50LatencyMillis; }
    public long p95LatencyMillis() { return p95LatencyMillis; }
    public int errorCount() { return errorCount; }
    public int caseCount() { return results.size(); }

    public static final class CategorySummary {
        private final String category;
        private final int count;
        private final int passed;
        private final double meanScore;
        private final double passRate;
        private final long meanLatencyMillis;

        public CategorySummary(String category, int count, int passed, double meanScore, double passRate, long meanLatencyMillis) {
            this.category = category;
            this.count = count;
            this.passed = passed;
            this.meanScore = meanScore;
            this.passRate = passRate;
            this.meanLatencyMillis = meanLatencyMillis;
        }

        static CategorySummary from(String category, List<EvalResult> rs) {
            int n = Math.max(1, rs.size());
            double s = 0;
            int p = 0;
            long lat = 0;
            for (EvalResult r : rs) {
                s += r.score();
                if (r.passed()) p++;
                lat += r.latencyMillis();
            }
            return new CategorySummary(category, rs.size(), p, s / n, (double) p / n, lat / n);
        }

        public String category() { return category; }
        public int count() { return count; }
        public int passed() { return passed; }
        public double meanScore() { return meanScore; }
        public double passRate() { return passRate; }
        public long meanLatencyMillis() { return meanLatencyMillis; }
    }
}
