package Future.Jarvis.eval.controllers;

import Future.Jarvis.eval.benchmarks.BenchmarkSuite;
import Future.Jarvis.eval.benchmarks.BenchmarkSuiteResult;
import Future.Jarvis.eval.core.EvalReport;
import Future.Jarvis.eval.core.EvalRunner;
import Future.Jarvis.eval.report.ReportWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Phase C evaluation HTTP surface.
 *
 * Endpoints are read-only and idempotent — they trigger evaluations but do not
 * mutate user-visible state. Long-running runs are not exposed; for those, the
 * scheduled job in {@code EvaluationSchedule} should be used.
 */
@Slf4j
@RestController
@RequestMapping("/api/eval")
@RequiredArgsConstructor
public class EvaluationController {

    private final EvalRunner runner;
    private final BenchmarkSuite benchmarkSuite;
    private final ReportWriter reportWriter;

    @GetMapping("/categories")
    public ResponseEntity<Map<String, Object>> categories() {
        return ResponseEntity.ok(Map.of("categories", runner.allCategories()));
    }

    @PostMapping("/run")
    public ResponseEntity<Map<String, Object>> run(@RequestBody(required = false) RunRequest request) {
        List<String> categories = request == null || request.categories == null || request.categories.isEmpty()
                ? List.copyOf(runner.allCategories())
                : request.categories;

        EvalReport report = runner.runForCategories(categories);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("runId", report.runId());
        body.put("overallScore", report.overallScore());
        body.put("overallPassRate", report.overallPassRate());
        body.put("p50LatencyMillis", report.p50LatencyMillis());
        body.put("p95LatencyMillis", report.p95LatencyMillis());
        body.put("errorCount", report.errorCount());
        body.put("caseCount", report.caseCount());
        body.put("byCategory", report.byCategory());

        if (request != null && Boolean.TRUE.equals(request.persist)) {
            try {
                Path dir = Paths.get("reports", "eval");
                Path md = reportWriter.writeMarkdown(report, dir);
                Path json = reportWriter.writeJson(report, dir);
                body.put("markdownReport", md.toString());
                body.put("jsonReport", json.toString());
            } catch (IOException e) {
                log.warn("Failed to persist report: {}", e.getMessage());
            }
        }
        return ResponseEntity.ok(body);
    }

    @PostMapping("/benchmark")
    public ResponseEntity<Map<String, Object>> benchmark() {
        BenchmarkSuiteResult r = benchmarkSuite.runAll();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("aggregateScore", r.aggregateScore());
        Map<String, Object> families = new LinkedHashMap<>();
        for (Map.Entry<String, EvalReport> e : r.reports().entrySet()) {
            EvalReport rep = e.getValue();
            families.put(e.getKey(), Map.of(
                    "runId", rep.runId(),
                    "overallScore", rep.overallScore(),
                    "passRate", rep.overallPassRate(),
                    "p50ms", rep.p50LatencyMillis(),
                    "p95ms", rep.p95LatencyMillis(),
                    "errors", rep.errorCount()
            ));
        }
        body.put("families", families);
        return ResponseEntity.ok(body);
    }

    public static class RunRequest {
        public List<String> categories;
        public Boolean persist;
    }
}
