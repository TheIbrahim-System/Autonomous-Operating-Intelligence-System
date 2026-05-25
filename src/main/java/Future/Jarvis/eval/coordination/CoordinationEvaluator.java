package Future.Jarvis.eval.coordination;

import Future.Jarvis.eval.core.EvalCase;
import Future.Jarvis.eval.core.EvalResult;
import Future.Jarvis.eval.core.Evaluator;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Grades multi-agent coordination quality.
 *
 * Each case carries:
 *   - "agents": list of agent capabilities
 *   - "task_assignments": map of subtask -> chosen agent (from the orchestrator under test)
 *   - "optimal_assignments": map of subtask -> capability required
 *
 * The evaluator scores:
 *   - delegation quality: assignments match capability requirements
 *   - coordination latency: simulated total path length
 *   - synchronization stability: no cyclic dependencies
 *   - workflow efficiency: parallelizable subtasks dispatched in parallel
 *
 * This is a structural evaluator — it grades the assignments / DAG. It does NOT
 * call the LLM. That keeps coordination grading deterministic and fast.
 */
@Component
public class CoordinationEvaluator implements Evaluator {

    @Override
    public String category() { return "coordination"; }

    @Override
    @SuppressWarnings("unchecked")
    public EvalResult evaluate(EvalCase c) {
        long start = System.nanoTime();
        Map<String, Object> rubric = c.rubric();

        Map<String, String> chosen = castMap(rubric.get("task_assignments"));
        Map<String, String> required = castMap(rubric.get("optimal_assignments"));
        Map<String, List<String>> capabilities = castMapOfLists(rubric.get("agents"));
        List<List<String>> dependencies = castListOfLists(rubric.get("dependencies"));
        List<List<String>> parallelizable = castListOfLists(rubric.get("parallelizable_groups"));

        double delegation = delegationScore(chosen, required, capabilities);
        double cycles = cycleScore(chosen.keySet(), dependencies);
        double parallelism = parallelismScore(chosen, parallelizable);
        double latency = latencyScore(chosen.size(), parallelizable);

        double composite = (delegation + cycles + parallelism + latency) / 4.0;
        boolean passed = composite >= passThreshold(c) && cycles == 1.0;

        List<String> passed_ = new ArrayList<>();
        List<String> failed = new ArrayList<>();
        add("delegation_quality", delegation, passed_, failed);
        add("synchronization_stability", cycles, passed_, failed);
        add("workflow_parallelism", parallelism, passed_, failed);
        add("coordination_latency", latency, passed_, failed);

        Map<String, Object> details = new HashMap<>();
        details.put("delegation_score", delegation);
        details.put("cycle_free", cycles == 1.0);
        details.put("parallelism_score", parallelism);
        details.put("latency_score", latency);
        details.put("assignments", chosen);

        long elapsed = (System.nanoTime() - start) / 1_000_000L;
        return new EvalResult(c.id(), category(), chosen.toString(), passed,
                composite, 0.95, elapsed, failed, passed_, details, null);
    }

    private double delegationScore(Map<String, String> chosen, Map<String, String> required,
                                   Map<String, List<String>> capabilities) {
        if (required.isEmpty()) return 1.0;
        int correct = 0;
        for (Map.Entry<String, String> e : required.entrySet()) {
            String task = e.getKey();
            String reqCap = e.getValue();
            String agent = chosen.get(task);
            if (agent == null) continue;
            List<String> caps = capabilities.getOrDefault(agent, List.of());
            if (caps.contains(reqCap)) correct++;
        }
        return (double) correct / required.size();
    }

    private double cycleScore(Set<String> nodes, List<List<String>> dependencies) {
        Map<String, List<String>> adj = new HashMap<>();
        for (String n : nodes) adj.put(n, new ArrayList<>());
        for (List<String> dep : dependencies) {
            if (dep.size() >= 2) {
                adj.computeIfAbsent(dep.get(0), k -> new ArrayList<>()).add(dep.get(1));
            }
        }
        Set<String> visiting = new HashSet<>();
        Set<String> done = new HashSet<>();
        for (String n : adj.keySet()) {
            if (hasCycle(n, adj, visiting, done)) return 0.0;
        }
        return 1.0;
    }

    private boolean hasCycle(String node, Map<String, List<String>> adj,
                             Set<String> visiting, Set<String> done) {
        if (done.contains(node)) return false;
        if (visiting.contains(node)) return true;
        visiting.add(node);
        for (String next : adj.getOrDefault(node, List.of())) {
            if (hasCycle(next, adj, visiting, done)) return true;
        }
        visiting.remove(node);
        done.add(node);
        return false;
    }

    private double parallelismScore(Map<String, String> chosen, List<List<String>> parallelizable) {
        if (parallelizable.isEmpty() || chosen.isEmpty()) return 1.0;
        // We reward when each parallel group's tasks are distributed across distinct agents.
        int totalGroups = 0;
        double sum = 0;
        for (List<String> group : parallelizable) {
            if (group == null || group.isEmpty()) continue;
            totalGroups++;
            Set<String> agentsUsed = new HashSet<>();
            for (String task : group) {
                String agent = chosen.get(task);
                if (agent != null) agentsUsed.add(agent);
            }
            sum += (double) agentsUsed.size() / group.size();
        }
        return totalGroups == 0 ? 1.0 : sum / totalGroups;
    }

    private double latencyScore(int taskCount, List<List<String>> parallelizable) {
        if (taskCount == 0) return 1.0;
        int parallelTasks = 0;
        for (List<String> g : parallelizable) parallelTasks += g.size();
        // Critical path length ~ taskCount - (parallelTasks - parallelGroups)
        int groups = parallelizable.size();
        int saved = Math.max(0, parallelTasks - groups);
        int criticalPath = Math.max(1, taskCount - saved);
        return 1.0 - ((double) (criticalPath - 1) / Math.max(1, taskCount));
    }

    private double passThreshold(EvalCase c) {
        Object t = c.rubric().get("pass_threshold");
        return t instanceof Number n ? n.doubleValue() : 0.6;
    }

    @SuppressWarnings("unchecked")
    private Map<String, String> castMap(Object o) {
        if (o instanceof Map<?, ?> m) {
            Map<String, String> out = new HashMap<>();
            for (Map.Entry<?, ?> e : m.entrySet()) out.put(String.valueOf(e.getKey()), String.valueOf(e.getValue()));
            return out;
        }
        return Map.of();
    }

    @SuppressWarnings("unchecked")
    private Map<String, List<String>> castMapOfLists(Object o) {
        Map<String, List<String>> out = new HashMap<>();
        if (o instanceof Map<?, ?> m) {
            for (Map.Entry<?, ?> e : m.entrySet()) {
                Object v = e.getValue();
                if (v instanceof List<?> l) {
                    List<String> ss = new ArrayList<>();
                    for (Object x : l) ss.add(String.valueOf(x));
                    out.put(String.valueOf(e.getKey()), ss);
                }
            }
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private List<List<String>> castListOfLists(Object o) {
        List<List<String>> out = new ArrayList<>();
        if (o instanceof List<?> l) {
            for (Object x : l) {
                if (x instanceof List<?> inner) {
                    List<String> ss = new ArrayList<>();
                    for (Object y : inner) ss.add(String.valueOf(y));
                    out.add(ss);
                }
            }
        }
        return out;
    }

    private void add(String name, double s, List<String> p, List<String> f) {
        if (s >= 0.5) p.add(name); else f.add(name);
    }
}
