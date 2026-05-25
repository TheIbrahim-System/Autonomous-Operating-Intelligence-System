package Future.Jarvis.agents.framework.communication;

import Future.Jarvis.agents.framework.Agent;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.*;

/**
 * Inter-Agent Communication Bus
 * Manages message routing, delivery, and acknowledgment between agents
 */
@Slf4j
public class AgentCommunicationBus {

    private final Map<String, AgentMessage> messageRegistry;
    private final Map<String, Queue<AgentMessage>> agentQueues;
    private final ExecutorService deliveryExecutor;
    private final ExecutorService processingExecutor;

    public AgentCommunicationBus(int threadPoolSize) {
        this.messageRegistry = new ConcurrentHashMap<>();
        this.agentQueues = new ConcurrentHashMap<>();
        this.deliveryExecutor = Executors.newFixedThreadPool(Math.max(2, threadPoolSize / 2));
        this.processingExecutor = Executors.newFixedThreadPool(threadPoolSize);
    }

    /**
     * Register an agent for message reception
     */
    public void registerAgent(String agentId) {
        agentQueues.putIfAbsent(agentId, new ConcurrentLinkedQueue<>());
        log.debug("Agent registered for messaging: {}", agentId);
    }

    /**
     * Unregister an agent
     */
    public void unregisterAgent(String agentId) {
        agentQueues.remove(agentId);
        log.debug("Agent unregistered from messaging: {}", agentId);
    }

    /**
     * Send a message from one agent to another
     */
    public void sendMessage(AgentMessage message) {
        recordMessage(message);
        
        deliveryExecutor.submit(() -> {
            try {
                Queue<AgentMessage> queue = agentQueues.get(message.getRecipientId());
                if (queue != null) {
                    queue.add(message);
                    log.debug("Message delivered to agent {}: {}",
                        message.getRecipientId(), message.getMessageType());
                } else {
                    log.warn("Recipient agent not found: {}", message.getRecipientId());
                }
            } catch (Exception e) {
                log.error("Error delivering message: {}", e.getMessage(), e);
            }
        });
    }

    /**
     * Broadcast a message to all agents
     */
    public void broadcast(AgentMessage message) {
        recordMessage(message);
        
        deliveryExecutor.submit(() -> {
            agentQueues.forEach((agentId, queue) -> {
                if (!agentId.equals(message.getSenderId())) {
                    queue.add(message);
                }
            });
            log.debug("Message broadcast from {}: {}", message.getSenderId(), message.getMessageType());
        });
    }

    /**
     * Get next message for an agent (non-blocking)
     */
    public AgentMessage pollMessage(String agentId) {
        Queue<AgentMessage> queue = agentQueues.get(agentId);
        if (queue != null) {
            return queue.poll();
        }
        return null;
    }

    /**
     * Get next message for an agent (blocking with timeout)
     */
    public AgentMessage waitMessage(String agentId, long timeoutMs) throws InterruptedException {
        Queue<AgentMessage> queue = agentQueues.get(agentId);
        if (queue == null) {
            return null;
        }

        long startTime = System.currentTimeMillis();
        while (System.currentTimeMillis() - startTime < timeoutMs) {
            AgentMessage msg = queue.poll();
            if (msg != null) {
                return msg;
            }
            Thread.sleep(10);
        }
        return null;
    }

    /**
     * Get pending message count for an agent
     */
    public int getPendingMessageCount(String agentId) {
        Queue<AgentMessage> queue = agentQueues.get(agentId);
        return queue != null ? queue.size() : 0;
    }

    /**
     * Record message for tracing
     */
    private void recordMessage(AgentMessage message) {
        messageRegistry.put(message.getMessageId(), message);
    }

    /**
     * Get message history (by sender)
     */
    public List<AgentMessage> getMessageHistory(String agentId, int limit) {
        return messageRegistry.values().stream()
            .filter(m -> m.getSenderId().equals(agentId))
            .sorted(Comparator.comparing(AgentMessage::getTimestamp).reversed())
            .limit(limit)
            .toList();
    }

    /**
     * Get communication topology
     */
    public Map<String, Object> getCommunicationStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("totalMessages", messageRegistry.size());
        status.put("activeAgents", agentQueues.size());
        
        Map<String, Integer> queueSizes = new HashMap<>();
        agentQueues.forEach((agentId, queue) -> queueSizes.put(agentId, queue.size()));
        status.put("queueSizes", queueSizes);
        
        return status;
    }

    /**
     * Shutdown communication bus
     */
    public void shutdown() {
        log.info("Shutting down communication bus");
        deliveryExecutor.shutdown();
        processingExecutor.shutdown();
        try {
            if (!deliveryExecutor.awaitTermination(30, TimeUnit.SECONDS)) {
                deliveryExecutor.shutdownNow();
            }
            if (!processingExecutor.awaitTermination(30, TimeUnit.SECONDS)) {
                processingExecutor.shutdownNow();
            }
        } catch (InterruptedException e) {
            deliveryExecutor.shutdownNow();
            processingExecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
