package Future.Jarvis.eval.report;

import Future.Jarvis.eval.core.EvalReport;
import Future.Jarvis.eval.core.EvalResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;

/**
 * Writes evaluation reports as JSON + Markdown.
 *
 * Markdown is the human-readable summary; JSON is the machine-readable record
 * for tracking quality over time.
 */
@Slf4j
@Component
public class ReportWriter {

    private final ObjectMapper mapper;

    public ReportWriter() {
        this.mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
    }

    public Path writeJson(EvalReport report, Path outputDir) throws IOException {
        Files.createDirectories(outputDir);
        Path file = outputDir.resolve(report.runId() + ".json");
        Map<String, Object> payload = Map.of(
                "runId", report.runId(),
                "startedAt", report.startedAt().toString(),
                "finishedAt", report.finishedAt().toString(),
                "overallScore", report.overallScore(),
                "overallPassRate", report.overallPassRate(),
                "p50LatencyMillis", report.p50LatencyMillis(),
                "p95LatencyMillis", report.p95LatencyMillis(),
                "errorCount", report.errorCount(),
                "caseCount", report.caseCount(),
                "byCategory", report.byCategory(),
                "results", report.results()
        );
        mapper.writeValue(file.toFile(), payload);
        log.info("Wrote eval JSON report to {}", file);
        return file;
    }

    public Path writeMarkdown(EvalReport report, Path outputDir) throws IOException {
        Files.createDirectories(outputDir);
        Path file = outputDir.resolve(report.runId() + ".md");
        StringBuilder sb = new StringBuilder();
        sb.append("# Eval Report ").append(report.runId()).append("\n\n");
        sb.append("- Started: ").append(report.startedAt()).append("\n");
        sb.append("- Finished: ").append(report.finishedAt()).append("\n");
        sb.append("- Cases: ").append(report.caseCount()).append("\n");
        sb.append("- Errors: ").append(report.errorCount()).append("\n");
        sb.append("- Overall score: ").append(fmt(report.overallScore())).append("\n");
        sb.append("- Overall pass rate: ").append(fmt(report.overallPassRate())).append("\n");
        sb.append("- p50 latency: ").append(report.p50LatencyMillis()).append(" ms\n");
        sb.append("- p95 latency: ").append(report.p95LatencyMillis()).append(" ms\n\n");

        sb.append("## By category\n\n");
        sb.append("| Category | Count | Passed | Mean score | Pass rate | Mean latency |\n");
        sb.append("|---|---|---|---|---|---|\n");
        for (Map.Entry<String, EvalReport.CategorySummary> e : report.byCategory().entrySet()) {
            EvalReport.CategorySummary s = e.getValue();
            sb.append("| ").append(s.category())
                    .append(" | ").append(s.count())
                    .append(" | ").append(s.passed())
                    .append(" | ").append(fmt(s.meanScore()))
                    .append(" | ").append(fmt(s.passRate()))
                    .append(" | ").append(s.meanLatencyMillis()).append(" ms |\n");
        }
        sb.append("\n## Failed cases\n\n");
        long failed = report.results().stream().filter(r -> !r.passed()).count();
        if (failed == 0) {
            sb.append("_None_\n");
        } else {
            for (EvalResult r : report.results()) {
                if (r.passed()) continue;
                sb.append("- **").append(r.caseId()).append("** [").append(r.category())
                        .append("] score=").append(fmt(r.score()))
                        .append(" failed: ").append(r.failedChecks()).append("\n");
            }
        }
        sb.append("\n_Generated at ").append(Instant.now()).append("_\n");

        Files.writeString(file, sb.toString());
        log.info("Wrote eval Markdown report to {}", file);
        return file;
    }

    private static String fmt(double d) {
        return String.format(Locale.ROOT, "%.3f", d);
    }
}
