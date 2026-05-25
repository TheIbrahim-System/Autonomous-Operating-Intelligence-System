package Future.Jarvis.eval.memory;

import Future.Jarvis.eval.core.EvalCase;
import Future.Jarvis.eval.core.ScoringUtils;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Default {@link MemoryRetrievalProbe} that uses the corpus embedded in each
 * eval case's rubric.
 *
 * Rubric shape:
 *   "corpus": [ { "id": "m1", "text": "..." }, { "id": "m2", "text": "..." } ]
 *   "relevant_ids": [ "m1" ]
 *   "top_k": 3
 *
 * Scoring is jaccard-token overlap between the case's input and each document's
 * text. This gives the evaluator a deterministic, reproducible baseline retriever
 * to grade against — independent of the production memory store.
 *
 * The {@link Future.Jarvis.eval.memory.advanced.HybridMemoryRetriever} can be
 * substituted as a higher-quality retriever for ablation studies.
 */
@Component
public class InlineCorpusMemoryProbe implements MemoryRetrievalProbe {

    @Override
    @SuppressWarnings("unchecked")
    public Result retrieve(EvalCase evalCase) {
        Map<String, Object> rubric = evalCase.rubric();
        Object rawCorpus = rubric.get("corpus");
        if (!(rawCorpus instanceof List<?> raw)) {
            return new Result(List.of(), "", 0.0);
        }
        int topK = rubric.get("top_k") instanceof Number n ? n.intValue() : 3;

        record Scored(String id, String text, double score) {}
        List<Scored> scored = new ArrayList<>();
        for (Object o : raw) {
            if (!(o instanceof Map<?, ?> m)) continue;
            String id = String.valueOf(m.get("id"));
            String text = String.valueOf(m.getOrDefault("text", ""));
            double s = ScoringUtils.jaccard(evalCase.input(), text);
            scored.add(new Scored(id, text, s));
        }
        scored.sort((a, b) -> Double.compare(b.score, a.score));
        List<Scored> top = scored.stream().limit(Math.max(1, topK)).toList();

        List<String> ids = new ArrayList<>();
        StringBuilder context = new StringBuilder();
        double bestScore = top.isEmpty() ? 0.0 : top.get(0).score;
        for (Scored s : top) {
            ids.add(s.id);
            context.append("- ").append(s.text).append("\n");
        }
        // Confidence: best similarity, but capped if there's no meaningful match
        double confidence = bestScore < 0.05 ? 0.05 : Math.min(1.0, bestScore * 1.2);
        return new Result(ids, context.toString().trim(), confidence);
    }
}
