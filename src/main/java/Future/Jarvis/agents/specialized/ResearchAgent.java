package Future.Jarvis.agents.specialized;

import Future.Jarvis.agents.framework.Agent;
import Future.Jarvis.agents.framework.planning.ExecutionPlan;
import lombok.extern.slf4j.Slf4j;

import java.util.*;

/**
 * Research Agent
 * Responsible for information gathering, source analysis, and knowledge synthesis.
 */
@Slf4j
public class ResearchAgent extends Agent {

    private List<String> knownSources;
    private Map<String, String> researchFindings;
    private int researchTasksCompleted;

    public ResearchAgent(String agentId) {
        super(agentId, "RESEARCH", "Information Gathering & Analysis");
        this.knownSources = new ArrayList<>();
        this.researchFindings = new HashMap<>();
        this.researchTasksCompleted = 0;
        setupMessageHandlers();
        initializeSources();
    }

    private void setupMessageHandlers() {
        messageHandlers.put("RESEARCH_REQUEST", message -> {
            log.info("Research agent received request");
            String topic = (String) message.getPayload().get("topic");
            Map<String, Object> findings = conductResearch(topic);
            recordActivity();
        });
    }

    private void initializeSources() {
        knownSources.addAll(Arrays.asList(
            "INTERNAL_KB", "EXTERNAL_SOURCES", "USER_CONTEXT", "SYSTEM_LOGS", "KNOWLEDGE_BASE"
        ));
    }

    public Map<String, Object> conductResearch(String topic) {
        recordActivity();
        researchTasksCompleted++;

        Map<String, Object> findings = new HashMap<>();
        findings.put("topic", topic);
        findings.put("sources", knownSources);
        findings.put("timestamp", System.currentTimeMillis());

        String synthesizedKnowledge = "Research completed for: " + topic;
        researchFindings.put(topic, synthesizedKnowledge);
        findings.put("summary", synthesizedKnowledge);

        successRate = 0.95; // Simulated success rate

        return findings;
    }

    @Override
    public Map<String, Object> reason(Map<String, Object> context) {
        recordActivity();
        return conductResearch((String) context.get("topic"));
    }

    @Override
    public void execute(ExecutionPlan plan) {
        recordActivity();
        executionCount++;
        log.info("Research agent executing plan: {}", plan.getPlanId());
    }

    @Override
    public Map<String, Object> reflect() {
        recordActivity();
        return Map.of(
            "agentId", agentId,
            "tasksCompleted", researchTasksCompleted,
            "findingsCount", researchFindings.size(),
            "knownSources", knownSources.size(),
            "successRate", successRate
        );
    }

    @Override
    protected void onInitialize() {}

    @Override
    protected void onActivate() {}

    @Override
    protected void onDeactivate() {}

    @Override
    protected void onShutdown() {}
}
