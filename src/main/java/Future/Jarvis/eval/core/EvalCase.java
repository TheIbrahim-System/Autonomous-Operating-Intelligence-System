package Future.Jarvis.eval.core;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * A single graded evaluation case. Each case has:
 *  - an id (stable across runs)
 *  - a category (reasoning, planning, memory, coordination, autonomous)
 *  - an input the system under test is asked to handle
 *  - an expected outcome (or set of acceptable outcomes / rubric data)
 *  - optional metadata for scoring (difficulty, weight, tags)
 *
 * Cases are deterministic and serializable so runs can be reproduced.
 */
public final class EvalCase {

    private final String id;
    private final String category;
    private final String input;
    private final Object expected;
    private final List<String> acceptableAnswers;
    private final double difficulty;
    private final double weight;
    private final List<String> tags;
    private final Map<String, Object> rubric;

    public EvalCase(String id,
                    String category,
                    String input,
                    Object expected,
                    List<String> acceptableAnswers,
                    double difficulty,
                    double weight,
                    List<String> tags,
                    Map<String, Object> rubric) {
        this.id = Objects.requireNonNull(id, "id");
        this.category = Objects.requireNonNull(category, "category");
        this.input = Objects.requireNonNull(input, "input");
        this.expected = expected;
        this.acceptableAnswers = acceptableAnswers == null ? List.of() : List.copyOf(acceptableAnswers);
        this.difficulty = difficulty;
        this.weight = weight <= 0 ? 1.0 : weight;
        this.tags = tags == null ? List.of() : List.copyOf(tags);
        this.rubric = rubric == null ? Map.of() : Map.copyOf(rubric);
    }

    public String id() { return id; }
    public String category() { return category; }
    public String input() { return input; }
    public Object expected() { return expected; }
    public List<String> acceptableAnswers() { return acceptableAnswers; }
    public double difficulty() { return difficulty; }
    public double weight() { return weight; }
    public List<String> tags() { return tags; }
    public Map<String, Object> rubric() { return rubric; }
}
