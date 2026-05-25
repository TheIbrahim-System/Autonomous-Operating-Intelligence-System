package Future.Jarvis.eval.core;

/**
 * The thin contract evaluators use to call the system under test.
 *
 * Keeping this interface narrow means we can:
 *  - swap to a stub for unit testing evaluators in isolation,
 *  - swap to a record/replay implementation for reproducible regression runs,
 *  - swap to the production AI router for live evaluation.
 *
 * Implementations must be side-effect-free with respect to user-visible state.
 */
public interface SystemUnderTest {

    /** Ask a question and return the raw textual answer. */
    String ask(String prompt);

    /**
     * Ask, but report how long the call took.
     */
    default Answer askTimed(String prompt) {
        long start = System.nanoTime();
        String out;
        String err = null;
        try {
            out = ask(prompt);
        } catch (Exception e) {
            out = "";
            err = e.getMessage();
        }
        long elapsedMillis = (System.nanoTime() - start) / 1_000_000L;
        return new Answer(out == null ? "" : out, elapsedMillis, err);
    }

    record Answer(String text, long latencyMillis, String error) {
        public boolean hasError() { return error != null && !error.isBlank(); }
    }
}
