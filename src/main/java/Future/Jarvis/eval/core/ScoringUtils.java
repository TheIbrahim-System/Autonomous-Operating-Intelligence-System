package Future.Jarvis.eval.core;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Deterministic, dependency-free scoring helpers.
 *
 * All functions here are pure: same inputs -> same outputs. Used by every evaluator
 * so that scoring is consistent across categories.
 */
public final class ScoringUtils {

    private ScoringUtils() {}

    public static String normalize(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFKD);
        n = n.replaceAll("\\p{M}+", "");
        return n.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    public static Set<String> tokens(String s) {
        String n = normalize(s);
        if (n.isEmpty()) return Set.of();
        return new HashSet<>(Arrays.asList(n.split(" ")));
    }

    /** Jaccard set similarity in [0,1]. */
    public static double jaccard(String a, String b) {
        Set<String> ta = tokens(a);
        Set<String> tb = tokens(b);
        if (ta.isEmpty() && tb.isEmpty()) return 1.0;
        if (ta.isEmpty() || tb.isEmpty()) return 0.0;
        Set<String> inter = new HashSet<>(ta);
        inter.retainAll(tb);
        Set<String> uni = new HashSet<>(ta);
        uni.addAll(tb);
        return (double) inter.size() / (double) uni.size();
    }

    /**
     * Token-level F1 - common metric for short-answer evaluation.
     * Returns value in [0,1].
     */
    public static double tokenF1(String predicted, String reference) {
        Set<String> p = tokens(predicted);
        Set<String> r = tokens(reference);
        if (p.isEmpty() && r.isEmpty()) return 1.0;
        if (p.isEmpty() || r.isEmpty()) return 0.0;
        Set<String> common = new HashSet<>(p);
        common.retainAll(r);
        if (common.isEmpty()) return 0.0;
        double precision = (double) common.size() / p.size();
        double recall = (double) common.size() / r.size();
        return 2 * precision * recall / (precision + recall);
    }

    /** True if any normalized acceptable answer is contained in normalized output. */
    public static boolean containsAnyAcceptable(String output, List<String> acceptable) {
        if (acceptable == null || acceptable.isEmpty()) return false;
        String o = normalize(output);
        if (o.isEmpty()) return false;
        for (String a : acceptable) {
            String na = normalize(a);
            if (!na.isEmpty() && o.contains(na)) return true;
        }
        return false;
    }

    /** Levenshtein-distance-based similarity in [0,1]. Used for short string equivalence. */
    public static double editSimilarity(String a, String b) {
        String na = normalize(a);
        String nb = normalize(b);
        if (na.isEmpty() && nb.isEmpty()) return 1.0;
        int maxLen = Math.max(na.length(), nb.length());
        if (maxLen == 0) return 1.0;
        int dist = levenshtein(na, nb);
        return 1.0 - ((double) dist / maxLen);
    }

    private static int levenshtein(String a, String b) {
        int[] prev = new int[b.length() + 1];
        int[] curr = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prev[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            curr[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                curr[j] = Math.min(Math.min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            }
            int[] tmp = prev; prev = curr; curr = tmp;
        }
        return prev[b.length()];
    }

    /** Linearly weight a score [0,1] by case weight, returning the weighted contribution. */
    public static double weighted(double score, double weight) {
        if (weight <= 0) return 0.0;
        return Math.max(0.0, Math.min(1.0, score)) * weight;
    }
}
