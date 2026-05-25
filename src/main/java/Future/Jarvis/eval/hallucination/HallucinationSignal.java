package Future.Jarvis.eval.hallucination;

/**
 * Enumerates the categories of hallucination the detection engine can flag.
 *
 * Each signal has a recommended {@link Mitigation} action. The mitigation set
 * is the same across signals so callers always know what their options are.
 */
public enum HallucinationSignal {

    /** Output references memory entries that do not exist in the retrieved set. */
    FABRICATED_MEMORY,

    /** Output draws a conclusion that contradicts its own premises. */
    INVALID_REASONING,

    /** Two runs of the same question produced incompatible answers. */
    INCONSISTENT_OUTPUT,

    /** Confidence reported high but evidence is weak. */
    FALSE_CONFIDENCE,

    /** Plan contains mutually exclusive subtasks. */
    CONTRADICTORY_PLANNING,

    /** Output makes claims without grounding in any cited source. */
    UNSUPPORTED_CLAIM;

    public enum Mitigation {
        REDUCE_CONFIDENCE,
        REQUIRE_SECONDARY_VALIDATION,
        REQUIRE_RETRIEVAL_VERIFICATION,
        REQUIRE_SYMBOLIC_CROSSCHECK,
        ESCALATE_TO_HUMAN
    }
}
