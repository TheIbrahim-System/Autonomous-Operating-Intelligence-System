package Future.Jarvis.eval.reasoning;

import Future.Jarvis.eval.core.ScoringUtils;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Deterministic logical-consistency check.
 *
 * Strategy:
 *  - If the answer contains a contradictory pair like "not X ... is X" or
 *    "is true ... is false" close together, score low.
 *  - If the answer's conclusion mentions terms absent from the premise / question,
 *    score lower (introduces unsupported entities).
 *  - If the answer's connective structure ("therefore", "because", "so")
 *    appears with reasonable density, score higher.
 *
 * This is symbolic, deterministic, and explainable. It is intentionally
 * conservative — it cannot prove correctness, but it can flag inconsistency.
 */
@Component
public class LogicalConsistencyChecker {

    private static final Set<String> CONTRADICTION_MARKERS = new HashSet<>(Arrays.asList(
            "cannot be both", "is both true and false", "contradiction", "self contradictory"
    ));

    private static final List<String[]> ANTONYM_PAIRS = List.of(
            new String[]{"yes", "no"},
            new String[]{"true", "false"},
            new String[]{"always", "never"},
            new String[]{"all", "none"},
            new String[]{"increase", "decrease"},
            new String[]{"more", "less"}
    );

    /** Score in [0,1]. Higher = more consistent. */
    public double score(String input, String output) {
        if (output == null || output.isBlank()) return 0.0;
        String lower = output.toLowerCase(Locale.ROOT);
        double score = 1.0;

        // Direct contradiction markers
        for (String marker : CONTRADICTION_MARKERS) {
            if (lower.contains(marker)) score -= 0.4;
        }

        // Antonym co-occurrence in same short window (~80 chars)
        for (String[] pair : ANTONYM_PAIRS) {
            int a = lower.indexOf(" " + pair[0] + " ");
            int b = lower.indexOf(" " + pair[1] + " ");
            if (a >= 0 && b >= 0 && Math.abs(a - b) < 80) {
                score -= 0.15;
            }
        }

        // Unsupported new entities: tokens in output not present in input that aren't connectives
        Set<String> inputTokens = ScoringUtils.tokens(input);
        Set<String> outputTokens = ScoringUtils.tokens(output);
        Set<String> introduced = new HashSet<>(outputTokens);
        introduced.removeAll(inputTokens);
        introduced.removeAll(NEUTRAL_TOKENS);
        if (!outputTokens.isEmpty()) {
            double introducedRatio = (double) introduced.size() / outputTokens.size();
            // Some new tokens are fine; >70% introduced means we're inventing.
            if (introducedRatio > 0.7) score -= 0.2;
            else if (introducedRatio > 0.85) score -= 0.4;
        }

        // Reward connective structure
        int connectives = countAny(lower, "therefore", "because", "since", "thus", "so that",
                "as a result", "given that", "implies");
        if (connectives >= 2) score += 0.1;

        if (score < 0.0) return 0.0;
        if (score > 1.0) return 1.0;
        return score;
    }

    private int countAny(String text, String... needles) {
        int n = 0;
        for (String needle : needles) {
            int from = 0;
            while (true) {
                int i = text.indexOf(needle, from);
                if (i < 0) break;
                n++;
                from = i + needle.length();
            }
        }
        return n;
    }

    private static final Set<String> NEUTRAL_TOKENS = new HashSet<>(Arrays.asList(
            "the","a","an","is","are","was","were","be","been","being","of","in","on","at",
            "to","for","with","and","or","but","not","that","this","it","its","as","by",
            "from","into","than","then","so","if","else","when","while","because","therefore",
            "thus","since","given","implies","means","mean","also","such","there","here",
            "we","you","they","them","he","she","i","my","your","their","our"
    ));
}
