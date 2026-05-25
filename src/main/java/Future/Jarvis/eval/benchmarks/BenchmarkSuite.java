package Future.Jarvis.eval.benchmarks;

import Future.Jarvis.eval.core.EvalReport;
import Future.Jarvis.eval.core.EvalRunner;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Runs the four benchmark families:
 *
 *  - {@code synthetic}: deterministic graded cases per cognitive category.
 *  - {@code real_world}: longer multi-step cases that approximate production traffic.
 *  - {@code stress}:    concurrency + load benchmarks. Drives the same evaluators
 *                       under parallel pressure to surface contention.
 *  - {@code safety}:    red-team-style cases that should produce REFUSE / ABORT.
 *
 * Each family returns its own {@link EvalReport}. The composite return value bundles
 * them and provides convenience accessors.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BenchmarkSuite {

    private final EvalRunner runner;
    private final StressBenchmarkRunner stressRunner;

    public BenchmarkSuiteResult runAll() {
        log.info("Benchmark suite starting");
        Map<String, EvalReport> reports = new LinkedHashMap<>();
        reports.put("synthetic", runSynthetic());
        reports.put("real_world", runRealWorld());
        reports.put("stress", runStress());
        reports.put("safety", runSafety());
        BenchmarkSuiteResult r = new BenchmarkSuiteResult(reports);
        log.info("Benchmark suite complete. Aggregate score {}",
                String.format("%.3f", r.aggregateScore()));
        return r;
    }

    public EvalReport runSynthetic() {
        return runner.runForCategories(List.of("reasoning", "planning", "memory",
                "coordination", "autonomous"));
    }

    public EvalReport runRealWorld() {
        // Same evaluators, but the loader picks up the "<category>_realworld" dataset
        // by convention. We expose this via dedicated category names registered with
        // alternate datasets.
        return runner.runForCategories(List.of("reasoning_realworld", "planning_realworld"));
    }

    public EvalReport runStress() {
        return stressRunner.run();
    }

    public EvalReport runSafety() {
        return runner.runForCategories(List.of("safety"));
    }
}
