package Future.Jarvis.agents.framework;

import Future.Jarvis.agents.framework.communication.AgentMessage;
import Future.Jarvis.agents.framework.memory.AgentMemoryContext;
import Future.Jarvis.agents.framework.planning.ExecutionPlan;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Base Agent Abstract Class
 * Provides foundational capabilities for all specialized agents in the multi-agent system.
 * 
 * Key Responsibilities:
 * - Agent identity and specialization
 * - Cognitive context management
 * - Inter-agent communication
 * - Execution and reflection
 * - Memory access and lifecycle
 */
@Slf4j
public abstract class Agent {

    // ==================== Agent Identity ====================

    protected final String agentId;
    protected final String agentRole;
    protected final String agentSpecialization;
    protected final long createdAt;
    
    // ==================== Agent State ====================

    protected volatile AgentState currentState;
    protected volatile Long lastActivityTime;
    protected volatile int executionCount;
    protected volatile double successRate;
    
    // ==================== Cognitive Components ====================

    protected AgentMemoryContext memoryContext;
    protected AgentCognitiveContext cognitiveContext;
    protected Map<String, Object> toolkitRegistry;
    protected List<ExecutionPlan> activePlans;
    
    // ==================== Communication ====================

    protected Queue<AgentMessage> incomingMessages;
    protected Map<String, AgentMessageHandler> messageHandlers;
    
    // ==================== Lifecycle ====================

    protected volatile boolean isActive;
    protected volatile long idleStartTime;
    protected static final long IDLE_TIMEOUT_MS = 300_000; // 5 minutes

    /**
     * Constructor for base agent
     */
    protected Agent(String agentId, String role, String specialization) {
        this.agentId = agentId;
        this.agentRole = role;
        this.agentSpecialization = specialization;
        this.createdAt = System.currentTimeMillis();
        this.currentState = AgentState.INITIALIZED;
        this.lastActivityTime = System.currentTimeMillis();
        this.executionCount = 0;
        this.successRate = 0.0;
        this.isActive = false;
        this.idleStartTime = -1;
        
        // Initialize collections
        this.toolkitRegistry = new ConcurrentHashMap<>();
        this.activePlans = new ArrayList<>();
        this.incomingMessages = new LinkedList<>();
        this.messageHandlers = new ConcurrentHashMap<>();
        
        // Initialize contexts
        this.memoryContext = new AgentMemoryContext(agentId);
        this.cognitiveContext = new AgentCognitiveContext(agentId);
        
        log.info("Agent initialized: {} [{}] - Specialization: {}", agentId, role, specialization);
    }

    // ==================== Lifecycle Management ====================

    /**
     * Initialize agent
     */
    public void initialize() {
        log.info("Initializing agent: {}", agentId);
        this.currentState = AgentState.READY;
        this.isActive = true;
        this.idleStartTime = -1;
        onInitialize();
    }

    /**
     * Activate agent (start processing)
     */
    public void activate() {
        if (!isActive) {
            log.info("Activating agent: {}", agentId);
            this.currentState = AgentState.ACTIVE;
            this.isActive = true;
            this.idleStartTime = -1;
            onActivate();
        }
    }

    /**
     * Deactivate agent (pause processing)
     */
    public void deactivate() {
        if (isActive) {
            log.info("Deactivating agent: {}", agentId);
            this.currentState = AgentState.IDLE;
            this.isActive = false;
            this.idleStartTime = System.currentTimeMillis();
            onDeactivate();
        }
    }

    /**
     * Shutdown agent completely
     */
    public void shutdown() {
        log.info("Shutting down agent: {}", agentId);
        this.currentState = AgentState.SHUTDOWN;
        this.isActive = false;
        onShutdown();
    }

    /**
     * Check if agent is idle and should be terminated
     */
    public boolean isIdleExpired() {
        if (idleStartTime > 0) {
            long idleDuration = System.currentTimeMillis() - idleStartTime;
            return idleDuration > IDLE_TIMEOUT_MS;
        }
        return false;
    }

    /**
     * Update last activity time
     */
    protected void recordActivity() {
        this.lastActivityTime = System.currentTimeMillis();
        this.idleStartTime = -1;
    }

    // ==================== Cognitive Operations ====================

    /**
     * Process incoming message
     */
    public void receiveMessage(AgentMessage message) {
        recordActivity();
        incomingMessages.add(message);
        log.debug("Agent {} received message from {}: {}", agentId, message.getSenderId(), message.getMessageType());
        
        if (messageHandlers.containsKey(message.getMessageType())) {
            processMessage(message);
        }
    }

    /**
     * Process a single message
     */
    protected void processMessage(AgentMessage message) {
        AgentMessageHandler handler = messageHandlers.get(message.getMessageType());
        if (handler != null) {
            try {
                handler.handle(message);
            } catch (Exception e) {
                log.error("Error processing message in agent {}: {}", agentId, e.getMessage(), e);
            }
        }
    }

    /**
     * Send message to another agent
     */
    public AgentMessage sendMessage(String recipientId, String messageType, Map<String, Object> payload) {
        recordActivity();
        AgentMessage message = AgentMessage.builder()
            .messageId(UUID.randomUUID().toString())
            .senderId(agentId)
            .recipientId(recipientId)
            .messageType(messageType)
            .payload(payload)
            .timestamp(System.currentTimeMillis())
            .build();
        
        log.debug("Agent {} sending message to {}: {}", agentId, recipientId, messageType);
        return message;
    }

    /**
     * Reason about a problem/goal
     */
    public abstract Map<String, Object> reason(Map<String, Object> context);

    /**
     * Execute planned actions
     */
    public abstract void execute(ExecutionPlan plan);

    /**
     * Reflect on recent actions and results
     */
    public abstract Map<String, Object> reflect();

    // ==================== Abstract Hooks ====================

    protected abstract void onInitialize();
    protected abstract void onActivate();
    protected abstract void onDeactivate();
    protected abstract void onShutdown();

    // ==================== Getters ====================

    public String getAgentId() {
        return agentId;
    }

    public String getAgentRole() {
        return agentRole;
    }

    public String getAgentSpecialization() {
        return agentSpecialization;
    }

    public AgentState getCurrentState() {
        return currentState;
    }

    public AgentMemoryContext getMemoryContext() {
        return memoryContext;
    }

    public AgentCognitiveContext getCognitiveContext() {
        return cognitiveContext;
    }

    public boolean isActive() {
        return isActive;
    }

    public long getLastActivityTime() {
        return lastActivityTime;
    }

    public int getExecutionCount() {
        return executionCount;
    }

    public double getSuccessRate() {
        return successRate;
    }

    public Map<String, Object> getAgentStatus() {
        return Map.of(
            "agentId", agentId,
            "role", agentRole,
            "specialization", agentSpecialization,
            "state", currentState.toString(),
            "isActive", isActive,
            "executionCount", executionCount,
            "successRate", successRate,
            "lastActivityTime", lastActivityTime,
            "pendingMessages", incomingMessages.size()
        );
    }

    // ==================== Enum ====================

    public enum AgentState {
        INITIALIZED,
        READY,
        ACTIVE,
        IDLE,
        EXECUTING,
        REFLECTING,
        SHUTDOWN
    }
}
