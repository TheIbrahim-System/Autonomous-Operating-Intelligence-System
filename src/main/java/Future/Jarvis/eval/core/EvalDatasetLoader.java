package Future.Jarvis.eval.core;

import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Loads evaluation datasets from classpath JSON files under {@code eval/datasets/}.
 *
 * The on-disk format is a single JSON array of case objects:
 *   [
 *     { "id": "...", "category": "...", "input": "...", "expected": "...",
 *       "acceptable": ["..."], "difficulty": 0.5, "weight": 1.0, "tags": ["..."],
 *       "rubric": { ... } },
 *     ...
 *   ]
 *
 * No third-party JSON dependency is required: Spring already pulls Jackson via
 * spring-boot-starter-web. We use a tiny tolerant parser that handles the
 * field set above.
 */
@Slf4j
@Component
public class EvalDatasetLoader {

    private final com.fasterxml.jackson.databind.ObjectMapper mapper =
            new com.fasterxml.jackson.databind.ObjectMapper();

    /**
     * Load all cases for the given dataset name, e.g. "reasoning" -> eval/datasets/reasoning.json.
     */
    public List<EvalCase> load(String datasetName) {
        String path = "classpath:eval/datasets/" + datasetName + ".json";
        try {
            PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
            Resource resource = resolver.getResource(path);
            if (!resource.exists()) {
                log.warn("Dataset not found: {}", path);
                return List.of();
            }
            try (InputStream in = resource.getInputStream()) {
                byte[] bytes = in.readAllBytes();
                String json = new String(bytes, StandardCharsets.UTF_8);
                return parseCases(json);
            }
        } catch (IOException e) {
            log.error("Failed to load dataset {}: {}", datasetName, e.getMessage());
            return List.of();
        }
    }

    @SuppressWarnings("unchecked")
    public List<EvalCase> parseCases(String json) {
        List<EvalCase> out = new ArrayList<>();
        try {
            List<Map<String, Object>> raw = mapper.readValue(
                    json,
                    mapper.getTypeFactory().constructCollectionType(List.class, Map.class));
            for (Map<String, Object> row : raw) {
                out.add(toCase(row));
            }
        } catch (Exception e) {
            log.error("Failed to parse dataset JSON: {}", e.getMessage());
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private EvalCase toCase(Map<String, Object> row) {
        String id = (String) row.getOrDefault("id", "unknown");
        String category = (String) row.getOrDefault("category", "reasoning");
        String input = (String) row.getOrDefault("input", "");
        Object expected = row.get("expected");
        List<String> acceptable = (List<String>) row.getOrDefault("acceptable", List.of());
        double difficulty = numberOrDefault(row.get("difficulty"), 0.5);
        double weight = numberOrDefault(row.get("weight"), 1.0);
        List<String> tags = (List<String>) row.getOrDefault("tags", List.of());
        Map<String, Object> rubric = (Map<String, Object>) row.getOrDefault("rubric", Map.of());
        return new EvalCase(id, category, input, expected, acceptable, difficulty, weight, tags, rubric);
    }

    private static double numberOrDefault(Object o, double dflt) {
        if (o == null) return dflt;
        if (o instanceof Number n) return n.doubleValue();
        try { return Double.parseDouble(o.toString()); } catch (Exception e) { return dflt; }
    }
}
