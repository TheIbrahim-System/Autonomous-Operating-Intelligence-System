package Future.Jarvis.agents.specialized;

import Future.Jarvis.agents.framework.Agent;
import Future.Jarvis.agents.framework.planning.ExecutionPlan;
import lombok.extern.slf4j.Slf4j;

import java.util.*;

/**
 * Memory Agent
 * Responsible for memory retrieval, semantic indexing, and context optimization.
 */
@Slf4j
public class MemoryAgent extends Agent {

    private Map<String, Map<String, Object>> indexedMemory;
    private Map<String, Long> accessFrequency;
    private int retrievalRequests;

    public MemoryAgent(String agentId) {
        super(agentId, "MEMORY", "Memory Management & Retrieval");
        this.indexedMemory = new HashMap<>();
        this.accessFrequency = new HashMap<>();
        this.retrievalRequests = 0;
        setupMessageHandlers();
    }

    private void setupMessageHandlers() {
        messageHandlers.put("MEMORY_QUERY", message -> {
            log.info("Memory agent received query");
            String query = (String) message.getPayload().get("query");
            Map<String, Object> results = queryMemory(query);
            recordActivity();
        });

        messageHandlers.put("MEMORY_STORE", message -> {
            log.info("Memory agent received store request");
            String key = (String) message.getPayload().get("key");
            Object value = message.getPayload().get("value");
            storeMemory(key, value);
            recordActivity();
        });
    }

    public Map<String, Object> queryMemory(String query) {
        recordActivity();
        retrievalRequests++;

        Map<String, Object> results = new HashMap<>();
        indexedMemory.forEach((key, value) -> {
            if (key.toLowerCase().contains(query.toLowerCase())) {
                results.put(key, value);
                accessFrequency.put(key, accessFrequency.getOrDefault(key, 0L) + 1);
            }
        });

        successRate = retrievalRequests > 0 ?
            (double) results.size() / Math.max(1, indexedMemory.size()) : 0.0;

        return results;
    }

    public void storeMemory(String key, Object value) {
        recordActivity();
        Map<String, Object> memoryItem = new HashMap<>();
        memoryItem.put("data", value);
        memoryItem.put("timestamp", System.currentTimeMillis());
        indexedMemory.put(key, memoryItem);
    }

    @Override
    public Map<String, Object> reason(Map<String, Object> context) {
        recordActivity();
        return queryMemory((String) context.get("query"));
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
            "memorySize", indexedMemory.size(),
            "retrievalRequests", retrievalRequests,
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

