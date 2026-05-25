package Future.Jarvis.eval.core;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;

/**
 * Orchestrates an evaluation run.
 *
 * For each registered {@link Evaluator}, the runner asks the {@link EvalDatasetLoader}
 * for the matching dataset and grades every case. Aggregated results are returned as
 * an {@link EvalReport}.
 *
 * The runner intentionally does NOT alter the evaluators' outputs. It only sequences
 * execution, collects results, and timestamps them.
 */
@Slf4j
@Service
public class EvalRunner {

    private final List<Evaluator> evaluators;
    private final EvalDatasetLoader datasetLoader;

    public EvalRunner(List<Evaluator> evaluators, EvalDatasetLoader datasetLoader) {
        this.evaluators = evaluators == null ? List.of() : evaluators;
        this.datasetLoader = datasetLoader;
    }

    /**
     * Run every evaluator against its canonical dataset.
     */
    public EvalReport runAll() {
        return runForCategories(allCategories());
    }

    /**
     * Run only the given categories. Unknown categories are skipped with a warning.
     */
    public EvalReport runForCategories(Collection<String> categories) {
        String runId = "eval-" + Instant.now().toEpochMilli();
        Instant started = Instant.now();
        log.info("Eval run {} starting. Categories: {}", runId, categories);

        List<EvalResult> results = new ArrayList<>();
        for (String cat : categories) {
            Evaluator evaluator = findEvaluator(cat);
            if (evaluator == null) {
                log.warn("No evaluator registered for category {}", cat);
                continue;
            }
            List<EvalCase> cases = datasetLoader.load(cat);
            if (cases.isEmpty()) {
                log.warn("No cases found for category {}", cat);
                continue;
            }
            log.info("Running {} cases for category {}", cases.size(), cat);
            results.addAll(evaluator.evaluateAll(cases));
        }

        EvalReport report = EvalReport.from(runId, started, results);
        log.info("Eval run {} complete. Overall score {} pass rate {} cases {}",
                runId,
                String.format(Locale.ROOT, "%.3f", report.overallScore()),
                String.format(Locale.ROOT, "%.3f", report.overallPassRate()),
                report.caseCount());
        return report;
    }

    /**
     * Run a custom list of in-memory cases through whichever evaluator matches each case's category.
     */
    public EvalReport runCases(List<EvalCase> cases) {
        String runId = "eval-adhoc-" + Instant.now().toEpochMilli();
        Instant started = Instant.now();
        List<EvalResult> results = new ArrayList<>();
        for (EvalCase c : cases) {
            Evaluator evaluator = findEvaluator(c.category());
            if (evaluator == null) {
                results.add(new EvalResult(
                        c.id(), c.category(), "", false, 0.0, 1.0, 0L,
                        List.of("no_evaluator_for_category"), List.of(), Map.of(),
                        "no evaluator registered for category " + c.category()));
                continue;
            }
            results.add(evaluator.evaluate(c));
        }
        return EvalReport.from(runId, started, results);
    }

    public Set<String> allCategories() {
        Set<String> set = new LinkedHashSet<>();
        for (Evaluator e : evaluators) set.add(e.category());
        return set;
    }

    private Evaluator findEvaluator(String category) {
        for (Evaluator e : evaluators) {
            if (e.category().equalsIgnoreCase(category)) return e;
        }
        return null;
    }
}
