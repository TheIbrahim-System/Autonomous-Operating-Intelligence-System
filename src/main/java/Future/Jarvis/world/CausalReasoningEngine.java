package Future.Jarvis.world;

import Future.Jarvis.world.model.CausalChain;
import Future.Jarvis.world.model.CausalLink;
import Future.Jarvis.world.model.WorldStateSnapshot;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class CausalReasoningEngine {

    public List<CausalChain> inferCausalChains(WorldStateSnapshot snapshot, Map<String, Object> temporalSignals) {
        List<CausalChain> chains = new ArrayList<>();
        Map<String, Object> state = snapshot.getWorldState();

        int activeGoals = intValue(state.get("activeGoalsCount"));
        int unprocessedEvents = intValue(state.get("unprocessedEventsCount"));
        int stalledGoals = intValue(state.getOrDefault("stalledGoalsCount", 0));
        double cognitiveLoad = doubleValue(state.get("cognitiveLoad"));
        boolean nightActivityDetected = Boolean.TRUE.equals(temporalSignals.get("nightActivityDetected"));

        if (stalledGoals > 0) {
            List<CausalLink> links = List.of(
                    new CausalLink("stalled goals", "reduced progress velocity", 0.82,
                            "Active goals without recent execution reduce throughput."),
                    new CausalLink("reduced progress velocity", "future schedule pressure", 0.76,
                            "Delayed completion increases backlog near deadlines.")
            );
            chains.add(new CausalChain(
                    "chain-stalled-goals",
                    "Goal progression",
                    links,
                    "Stalled goals are likely to create downstream schedule pressure.",
                    0.79
            ));
        }

        if (unprocessedEvents > 10) {
            List<CausalLink> links = List.of(
                    new CausalLink("event backlog", "attention fragmentation", 0.74,
                            "More pending events consume planning bandwidth."),
                    new CausalLink("attention fragmentation", "higher execution failure probability", 0.71,
                            "Fragmented attention degrades autonomous action quality.")
            );
            chains.add(new CausalChain(
                    "chain-event-backlog",
                    "Operational load",
                    links,
                    "Event backlog can drive cognitive fragmentation and execution risk.",
                    0.73
            ));
        }

        if (activeGoals >= 5 && cognitiveLoad > 0.7) {
            List<CausalLink> links = List.of(
                    new CausalLink("high parallel goals", "resource contention", 0.77,
                            "Concurrent priorities compete for limited execution bandwidth."),
                    new CausalLink("resource contention", "deferred commitments", 0.68,
                            "Conflict among priorities delays lower-ranked commitments.")
            );
            chains.add(new CausalChain(
                    "chain-goal-contention",
                    "Parallel objective pressure",
                    links,
                    "Too many concurrent goals can cause resource contention and deferrals.",
                    0.72
            ));
        }

        if (nightActivityDetected && activeGoals > 0) {
            List<CausalLink> links = List.of(
                    new CausalLink("late-hour activity", "temporal workflow concentration", 0.64,
                            "Work signals cluster in late time windows."),
                    new CausalLink("temporal workflow concentration", "predictable task window", 0.62,
                            "Concentrated timing improves next-action predictability.")
            );
            chains.add(new CausalChain(
                    "chain-night-pattern",
                    "Temporal behavior",
                    links,
                    "Night activity may shape a predictable workflow window.",
                    0.63
            ));
        }

        if (chains.isEmpty()) {
            chains.add(new CausalChain(
                    "chain-stable",
                    "Stable state",
                    List.of(new CausalLink("balanced workload", "stable execution trajectory", 0.6,
                            "No dominant negative causal pressure detected.")),
                    "No high-risk causal chain detected in current state.",
                    0.6
            ));
        }

        return chains;
    }

    private int intValue(Object value) {
        if (value instanceof Number n) {
            return n.intValue();
        }
        return 0;
    }

    private double doubleValue(Object value) {
        if (value instanceof Number n) {
            return n.doubleValue();
        }
        return 0.0;
    }
}
