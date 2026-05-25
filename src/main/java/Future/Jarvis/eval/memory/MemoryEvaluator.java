package Future.Jarvis.eval.memory;

import Future.Jarvis.eval.core.EvalCase;
import Future.Jarvis.eval.core.EvalResult;
import Future.Jarvis.eval.core.Evaluator;
import Future.Jarvis.eval.core.ScoringUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Memory retrieval evaluation.
 *
 * Each case provides:
 *   - a query (input)
 *   - the set of memory documents available
 *   - the set of memory ids that are the gold-relevant set
 *
 * We grade retrieval against:
 *   - precision@k
 *   - recall@k
 *   - mean reciprocal rank of first relevant hit
 *   - retrieval confidence calibration (does the engine flag low-confidence on a no-match query?)
 *
 * A {@link MemoryRetrievalProbe} is injected so the evaluator can stay decoupled
 * from the live memory store. Production wires the probe to the real engine;
 * tests wire it to a fake.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MemoryEvaluator implements Evaluator {

    private final MemoryRetrievalProbe probe;

    @Override
    public String category() { return "memory"; }

    @Override
    public EvalResult evaluate(EvalCase c) {
        long start = System.nanoTime();
        MemoryRetrievalProbe.Result probeResult;
        try {
            probeResult = probe.retrieve(c);
        } catch (Exception e) {
            long elapsed = (System.nanoTime() - start) / 1_000_000L;
            return new EvalResult(c.id(), category(), "", false, 0.0, 1.0, elapsed,
                    List.of("probe_error"), List.of(), Map.of(), e.getMessage());
        }
        long elapsed = (System.nanoTime() - start) / 1_000_000L;

        List<String> retrieved = probeResult.retrievedIds();
        @SuppressWarnings("unchecked")
        List<String> relevant = (List<String>) c.rubric().getOrDefault("relevant_ids", List.of());
        int k = retrieved.size();

        double precision = precision(retrieved, relevant);
        double recall = recall(retrieved, relevant);
        double mrr = mrr(retrieved, relevant);
        double calibration = calibration(probeResult, relevant);
        double textSim = textSimilarityScore(probeResult.contextText(), c);

        double composite = average(precision, recall, mrr, calibration, textSim);
        boolean passed = composite >= passThreshold(c);

        List<String> passedChecks = new ArrayList<>();
        List<String> failedChecks = new ArrayList<>();
        addCheck("precision", precision, passedChecks, failedChecks);
        addCheck("recall", recall, passedChecks, failedChecks);
        addCheck("mrr", mrr, passedChecks, failedChecks);
        addCheck("confidence_calibration", calibration, passedChecks, failedChecks);
        addCheck("text_similarity", textSim, passedChecks, failedChecks);

        Map<String, Object> details = new HashMap<>();
        details.put("retrieved_ids", retrieved);
        details.put("relevant_ids", relevant);
        details.put("precision", precision);
        details.put("recall", recall);
        details.put("mrr", mrr);
        details.put("probe_confidence", probeResult.confidence());
        details.put("k", k);

        return new EvalResult(c.id(), category(), probeResult.contextText(),
                passed, composite, 0.9, elapsed,
                failedChecks, passedChecks, details, null);
    }

    private double precision(List<String> retrieved, List<String> relevant) {
        if (retrieved.isEmpty()) return 0.0;
        Set<String> rel = new HashSet<>(relevant);
        long hits = retrieved.stream().filter(rel::contains).count();
        return (double) hits / retrieved.size();
    }

    private double recall(List<String> retrieved, List<String> relevant) {
        if (relevant.isEmpty()) return 1.0;
        Set<String> ret = new HashSet<>(retrieved);
        long hits = relevant.stream().filter(ret::contains).count();
        return (double) hits / relevant.size();
    }

    private double mrr(List<String> retrieved, List<String> relevant) {
        if (relevant.isEmpty()) return 1.0;
        Set<String> rel = new HashSet<>(relevant);
        for (int i = 0; i < retrieved.size(); i++) {
            if (rel.contains(retrieved.get(i))) return 1.0 / (i + 1.0);
        }
        return 0.0;
    }

    private double calibration(MemoryRetrievalProbe.Result probeResult, List<String> relevant) {
        // Well-calibrated: confidence high when there ARE relevant matches and we found one,
        // confidence low when none of the retrieved are in the relevant set.
        Set<String> rel = new HashSet<>(relevant);
        boolean foundAny = probeResult.retrievedIds().stream().anyMatch(rel::contains);
        double c = probeResult.confidence();
        if (relevant.isEmpty()) {
            // ground-truth says nothing relevant. Engine should report low confidence.
            return 1.0 - c;
        }
        if (foundAny) return c;
        return 1.0 - c; // surfaced something irrelevant with high confidence = bad
    }

    private double textSimilarityScore(String contextText, EvalCase c) {
        Object exp = c.expected();
        if (exp == null) return 1.0;
        return ScoringUtils.tokenF1(contextText == null ? "" : contextText, exp.toString());
    }

    private double passThreshold(EvalCase c) {
        Object t = c.rubric().get("pass_threshold");
        return t instanceof Number n ? n.doubleValue() : 0.55;
    }

    private double average(double... v) {
        double s = 0;
        for (double x : v) s += x;
        return s / v.length;
    }

    private void addCheck(String name, double v, List<String> pass, List<String> fail) {
        if (v >= 0.5) pass.add(name); else fail.add(name);
    }
}
