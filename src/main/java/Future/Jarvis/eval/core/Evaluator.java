package Future.Jarvis.eval.core;

import java.util.List;

/**
 * Strategy interface every evaluator implements.
 *
 * Contract:
 *  - {@link #category()} returns the canonical category name this evaluator handles.
 *  - {@link #evaluate(EvalCase)} executes the case against the system under test and
 *    grades the output. The returned {@link EvalResult} must be derived from real
 *    execution. No fabricated scoring. No self-reported confidence from the model.
 *  - Implementations MUST be deterministic given (caseId, system state) — i.e. when
 *    inputs and state are identical, scores match.
 */
public interface Evaluator {

    /** Canonical category. One of: reasoning, planning, memory, coordination, autonomous. */
    String category();

    /** Execute one case and grade it. Never throws — wrap errors into {@link EvalResult#error()}. */
    EvalResult evaluate(EvalCase evalCase);

    /** Convenience: evaluate a batch. Default sequential. Implementations may override for parallelism. */
    default List<EvalResult> evaluateAll(List<EvalCase> cases) {
        return cases.stream().map(this::evaluate).toList();
    }
}
