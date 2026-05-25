package Future.Jarvis.eval.benchmarks;

import Future.Jarvis.eval.core.EvalCase;
import Future.Jarvis.eval.core.EvalDatasetLoader;
import Future.Jarvis.eval.core.EvalReport;
import Future.Jarvis.eval.core.EvalResult;
import Future.Jarvis.eval.core.Evaluator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;

/**
 * Stress benchmarks. Runs reasoning + planning cases under concurrency to
 * exercise contention, throughput, and tail latency.
 *
 * No fake load — these are real evaluator invocations, just executed by a
 * fixed-size thread pool. Latency is measured by each evaluator and surfaces
 * through {@link EvalReport#p50LatencyMillis()} / {@link EvalReport#p95LatencyMillis()}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StressBenchmarkRunner {

    private final EvalDatasetLoader loader;
    private final List<Evaluator> evaluators;

    private static final int DEFAULT_CONCURRENCY = 4;
    private static final int DEFAULT_DUPLICATE_FACTOR = 3;

    public EvalReport run() {
        return run(DEFAULT_CONCURRENCY, DEFAULT_DUPLICATE_FACTOR);
    }

    public EvalReport run(int concurrency, int duplicateFactor) {
        String runId = "stress-" + Instant.now().toEpochMilli();
        Instant started = Instant.now();

        // Build the workload: reasoning + planning cases, each replicated duplicateFactor times.
        List<Pair> workload = new ArrayList<>();
        for (String cat : List.of("reasoning", "planning")) {
            Evaluator e = findEvaluator(cat);
            if (e == null) continue;
            List<EvalCase> cases = loader.load(cat);
            for (int i = 0; i < duplicateFactor; i++) {
                for (EvalCase c : cases) workload.add(new Pair(e, c));
            }
        }
        if (workload.isEmpty()) {
            log.warn("Stress workload empty");
            return EvalReport.from(runId, started, List.of());
        }

        ExecutorService pool = Executors.newFixedThreadPool(Math.max(1, concurrency));
        try {
            List<Future<EvalResult>> futures = new ArrayList<>();
            for (Pair p : workload) {
                futures.add(pool.submit(() -> p.evaluator.evaluate(p.evalCase)));
            }
            List<EvalResult> results = new ArrayList<>();
            for (Future<EvalResult> f : futures) {
                try {
                    results.add(f.get(60, TimeUnit.SECONDS));
                } catch (Exception e) {
                    log.warn("Stress task failed: {}", e.getMessage());
                }
            }
            return EvalReport.from(runId, started, results);
        } finally {
            pool.shutdown();
            try {
                if (!pool.awaitTermination(10, TimeUnit.SECONDS)) pool.shutdownNow();
            } catch (InterruptedException ie) {
                pool.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }

    private Evaluator findEvaluator(String category) {
        for (Evaluator e : evaluators) if (e.category().equalsIgnoreCase(category)) return e;
        return null;
    }

    private record Pair(Evaluator evaluator, EvalCase evalCase) {}
}
