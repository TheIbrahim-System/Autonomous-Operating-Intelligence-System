package Future.Jarvis.agents.specialized;

import Future.Jarvis.agents.framework.Agent;
import Future.Jarvis.agents.framework.planning.ExecutionPlan;
import lombok.extern.slf4j.Slf4j;

import java.util.*;

/**
 * Communication Agent
 * Responsible for inter-agent messaging, negotiation, and synchronization.
 */
@Slf4j
public class CommunicationAgent extends Agent {

    private Map<String, Map<String, Object>> activeNegotiations;
    private List<String> negotiationHistory;
    private int messagesProcessed;

    public CommunicationAgent(String agentId) {
        super(agentId, "COMMUNICATION", "Inter-Agent Communication & Negotiation");
        this.activeNegotiations = new HashMap<>();
        this.negotiationHistory = new ArrayList<>();
        this.messagesProcessed = 0;
        setupMessageHandlers();
    }

    private void setupMessageHandlers() {
        messageHandlers.put("NEGOTIATE", message -> {
            log.info("Communication agent handling negotiation");
            String topic = (String) message.getPayload().get("topic");
            List<String> parties = (List<String>) message.getPayload().get("parties");
            startNegotiation(topic, parties);
            recordActivity();
        });

        messageHandlers.put("SYNC_AGENTS", message -> {
            log.info("Communication agent synchronizing agents");
            synchronizeAgents((List<String>) message.getPayload().get("agents"));
            recordActivity();
        });
    }

    public void startNegotiation(String topic, List<String> parties) {
        recordActivity();

        Map<String, Object> negotiation = new HashMap<>();
        negotiation.put("topic", topic);
        negotiation.put("parties", new ArrayList<>(parties));
        negotiation.put("status", "ACTIVE");
        negotiation.put("startTime", System.currentTimeMillis());
        negotiation.put("proposals", new ArrayList<>());
        negotiation.put("agreements", new ArrayList<>());

        activeNegotiations.put(UUID.randomUUID().toString(), negotiation);
        successRate = 0.9;
    }

    public void synchronizeAgents(List<String> agents) {
        recordActivity();

        Map<String, Object> syncRecord = new HashMap<>();
        syncRecord.put("agents", agents);
        syncRecord.put("syncTime", System.currentTimeMillis());
        syncRecord.put("synchronized", true);

        negotiationHistory.add(syncRecord.toString());
    }

    public Map<String, Object> getActiveNegotiations() {
        return new HashMap<>(activeNegotiations);
    }

    @Override
    public Map<String, Object> reason(Map<String, Object> context) {
        recordActivity();
        messagesProcessed++;

        Map<String, Object> reasoning = new HashMap<>();
        reasoning.put("activeNegotiations", activeNegotiations.size());
        reasoning.put("messagesProcessed", messagesProcessed);
        reasoning.put("recommendation", "All parties synchronized");

        return reasoning;
    }

    @Override
    public void execute(ExecutionPlan plan) {
        recordActivity();
        executionCount++;
    }

    @Override
    public Map<String, Object> reflect() {
        recordActivity();
        return Map.of(
            "agentId", agentId,
            "messagesProcessed", messagesProcessed,
            "activeNegotiations", activeNegotiations.size(),
            "historicalNegotiations", negotiationHistory.size(),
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
