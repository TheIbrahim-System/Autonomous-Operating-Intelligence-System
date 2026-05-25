package Future.Jarvis.agents.framework;

import lombok.*;

import java.util.*;

/**
 * Agent Cognitive Context
 * Maintains reasoning state, goals, and context for an agent
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AgentCognitiveContext {

    private String agentId;
    
    // Current reasoning state
    private String currentGoal;
    private Map<String, Object> goalState;
    private List<String> reasoningSteps;
    
    // Environmental awareness
    private Map<String, Object> worldState;
    private Map<String, Object> otherAgentStates;
    
    // Knowledge and beliefs
    private Map<String, Object> internalBeliefs;
    private Map<String, Object> externalKnowledge;
    
    // Uncertainty and confidence
    private Double confidenceLevel;
    private List<String> uncertainties;
    
    // Plan tracking
    private String activePlanId;
    private Integer planProgress;
    
    // Metadata
    private Long createdAt;
    private Long lastUpdatedAt;

    public AgentCognitiveContext(String agentId) {
        this.agentId = agentId;
        this.goalState = new HashMap<>();
        this.reasoningSteps = new ArrayList<>();
        this.worldState = new HashMap<>();
        this.otherAgentStates = new HashMap<>();
        this.internalBeliefs = new HashMap<>();
        this.externalKnowledge = new HashMap<>();
        this.uncertainties = new ArrayList<>();
        this.confidenceLevel = 1.0;
        this.createdAt = System.currentTimeMillis();
        this.lastUpdatedAt = System.currentTimeMillis();
    }

    public void updateGoal(String goal, Map<String, Object> state) {
        this.currentGoal = goal;
        this.goalState = new HashMap<>(state);
        this.lastUpdatedAt = System.currentTimeMillis();
    }

    public void addReasoningStep(String step) {
        this.reasoningSteps.add(step);
        this.lastUpdatedAt = System.currentTimeMillis();
    }

    public void updateWorldState(Map<String, Object> state) {
        this.worldState = new HashMap<>(state);
        this.lastUpdatedAt = System.currentTimeMillis();
    }

    public void updateConfidence(Double confidence) {
        this.confidenceLevel = Math.max(0.0, Math.min(1.0, confidence));
        this.lastUpdatedAt = System.currentTimeMillis();
    }

    public void addUncertainty(String uncertainty) {
        this.uncertainties.add(uncertainty);
        this.lastUpdatedAt = System.currentTimeMillis();
    }

    public void clearUncertainties() {
        this.uncertainties.clear();
        this.lastUpdatedAt = System.currentTimeMillis();
    }
}
