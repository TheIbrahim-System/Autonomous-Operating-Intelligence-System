package Future.Jarvis.eval.memory;

import Future.Jarvis.eval.core.EvalCase;

import java.util.List;
import java.util.Objects;

/**
 * Decouples {@link MemoryEvaluator} from any specific memory store implementation.
 *
 * Production wires {@code CognitiveMemoryRetrievalProbe} (uses the live engine).
 * Tests can wire a fixture-backed probe that returns deterministic results.
 */
public interface MemoryRetrievalProbe {

    Result retrieve(EvalCase evalCase);

    final class Result {
        private final List<String> retrievedIds;
        private final String contextText;
        private final double confidence;

        public Result(List<String> retrievedIds, String contextText, double confidence) {
            this.retrievedIds = retrievedIds == null ? List.of() : List.copyOf(retrievedIds);
            this.contextText = contextText == null ? "" : contextText;
            this.confidence = Math.max(0.0, Math.min(1.0, confidence));
        }

        public List<String> retrievedIds() { return retrievedIds; }
        public String contextText() { return contextText; }
        public double confidence() { return confidence; }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Result r)) return false;
            return Double.compare(confidence, r.confidence) == 0
                    && Objects.equals(retrievedIds, r.retrievedIds)
                    && Objects.equals(contextText, r.contextText);
        }

        @Override
        public int hashCode() { return Objects.hash(retrievedIds, contextText, confidence); }
    }
}
