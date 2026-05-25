package Future.Jarvis.agents.orchestration;

import Future.Jarvis.agents.framework.Agent;
import Future.Jarvis.agents.framework.communication.AgentCommunicationBus;
import Future.Jarvis.agents.framework.communication.AgentMessage;
import Future.Jarvis.agents.framework.planning.ExecutionPlan;
import Future.Jarvis.agents.specialized.*;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

/**
 * Multi-Agent Coordinator / Orchestrator
 * Central orchestration layer managing task distribution, workload balancing, conflict resolution,
 * and execution coordination across all specialized agents.
 * 
 * Core Responsibilities:
 * - Agent lifecycle management (spawn, monitor, terminate)
 * - Task distribution and workload balancing
 * - Conflict resolution and arbitration
 * - Global state awareness
 * - Health monitoring and failover
 * - Priority management and escalation
 */
@Slf4j
public class MultiAgentCoordinator {

    private final String coordinatorId;
    private final AgentCommunicationBus communicationBus;
    private final Map<String, Agent> registeredAgents;
    private final ExecutorService agentExecutor;
    private final ScheduledExecutorService schedulerExecutor;
    
    // Coordination state
    private final Map<String, ExecutionPlan> activePlans;
    private final Map<String, CoordinationContext> coordinationContexts;
    private final Queue<CoordinationTask> taskQueue;
    private final AtomicBoolean isRunning;
    
    // Metrics and monitoring
    private volatile long totalTasksProcessed;
    private volatile long successfulTaskCompletion;
    private volatile long failedTaskCompletion;
    private volatile Double systemHealthScore;

    // Configuration
    private static final long AGENT_IDLE_CHECK_INTERVAL_MS = 60_000;
    private static final int MAX_AGENTS = 20;
    private static final int CORE_THREAD_POOL_SIZE = 10;

    public MultiAgentCoordinator(int threadPoolSize) {
        this.coordinatorId = "COORDINATOR_" + UUID.randomUUID().toString().substring(0, 8);
        this.communicationBus = new AgentCommunicationBus(threadPoolSize);
        this.registeredAgents = new ConcurrentHashMap<>();
        this.agentExecutor = Executors.newFixedThreadPool(Math.max(CORE_THREAD_POOL_SIZE, threadPoolSize));
        this.schedulerExecutor = Executors.newScheduledThreadPool(2);
        this.activePlans = new ConcurrentHashMap<>();
        this.coordinationContexts = new ConcurrentHashMap<>();
        this.taskQueue = new ConcurrentLinkedQueue<>();
        this.isRunning = new AtomicBoolean(false);
        this.totalTasksProcessed = 0;
        this.successfulTaskCompletion = 0;
        this.failedTaskCompletion = 0;
        this.systemHealthScore = 1.0;

        log.info("MultiAgentCoordinator initialized: {}", coordinatorId);
    }

    // ==================== Initialization ====================

    /**
     * Initialize coordinator and spawn default agents
     */
    public void initialize() {
        log.info("Initializing MultiAgentCoordinator");
        isRunning.set(true);

        // Spawn core agents
        spawnAgent(new PlannerAgent("planner_" + UUID.randomUUID().toString().substring(0, 6)));
        spawnAgent(new MemoryAgent("memory_" + UUID.randomUUID().toString().substring(0, 6)));
        spawnAgent(new ResearchAgent("research_" + UUID.randomUUID().toString().substring(0, 6)));
        spawnAgent(new ExecutionAgent("executor_" + UUID.randomUUID().toString().substring(0, 6)));
        spawnAgent(new ReflectionAgent("reflection_" + UUID.randomUUID().toString().substring(0, 6)));
        spawnAgent(new CommunicationAgent("comms_" + UUID.randomUUID().toString().substring(0, 6)));

        // Start background monitoring
        startHealthMonitoring();
        startTaskProcessing();

        log.info("MultiAgentCoordinator initialized with {} agents", registeredAgents.size());
    }

    // ==================== Agent Lifecycle ====================

    /**
     * Spawn a new agent
     */
    public synchronized void spawnAgent(Agent agent) {
        if (registeredAgents.size() >= MAX_AGENTS) {
            log.warn("Maximum agent limit reached: {}", MAX_AGENTS);
            return;
        }

        agent.initialize();
        registeredAgents.put(agent.getAgentId(), agent);
        communicationBus.registerAgent(agent.getAgentId());

        agentExecutor.submit(() -> {
            try {
                agent.activate();
                processAgentMessages(agent);
            } catch (Exception e) {
                log.error("Error in agent {}: {}", agent.getAgentId(), e.getMessage(), e);
            }
        });

        log.info("Agent spawned: {} [{}]", agent.getAgentId(), agent.getAgentRole());
    }

    /**
     * Terminate an idle agent
     */
    public synchronized void terminateAgent(String agentId) {
        Agent agent = registeredAgents.remove(agentId);
        if (agent != null) {
            agent.deactivate();
            agent.shutdown();
            communicationBus.unregisterAgent(agentId);
            log.info("Agent terminated: {}", agentId);
        }
    }

    /**
     * Get agent by ID
     */
    public Agent getAgent(String agentId) {
        return registeredAgents.get(agentId);
    }

    /**
     * Get all agents
     */
    public List<Agent> getAllAgents() {
        return new ArrayList<>(registeredAgents.values());
    }

    /**
     * Get agents by role
     */
    public List<Agent> getAgentsByRole(String role) {
        return registeredAgents.values().stream()
            .filter(a -> role.equals(a.getAgentRole()))
            .collect(Collectors.toList());
    }

    // ==================== Task Distribution ====================

    /**
     * Submit a task for coordination
     */
    public String submitTask(CoordinationTask task) {
        log.info("Task submitted: {} - {}", task.getTaskId(), task.getDescription());
        taskQueue.add(task);
        totalTasksProcessed++;
        return task.getTaskId();
    }

    /**
     * Distribute a goal/task across agents
     */
    public ExecutionPlan distributePlan(String goal, Map<String, Object> context) {
        log.info("Distributing plan for goal: {}", goal);

        // Get planner agent
        List<Agent> planners = getAgentsByRole("PLANNER");
        if (planners.isEmpty()) {
            log.error("No planner agents available");
            return null;
        }

        Agent planner = planners.get(0);
        ExecutionPlan plan = ((PlannerAgent) planner).createPlan(goal, context);

        activePlans.put(plan.getPlanId(), plan);

        // Create coordination context
        CoordinationContext coordContext = new CoordinationContext(plan);
        coordinationContexts.put(plan.getPlanId(), coordContext);

        // Delegate steps to assigned agents
        for (ExecutionPlan.PlanStep step : plan.getSteps()) {
            Agent assignedAgent = getAgent(step.getAssignedAgentId());
            if (assignedAgent != null) {
                AgentMessage delegationMsg = new AgentMessage();
                delegationMsg.setMessageId(UUID.randomUUID().toString());
                delegationMsg.setSenderId(coordinatorId);
                delegationMsg.setRecipientId(step.getAssignedAgentId());
                delegationMsg.setMessageType("EXECUTE_STEP");
                delegationMsg.setPayload(Map.of(
                    "stepNumber", step.getStepNumber(),
                    "description", step.getStepDescription(),
                    "planId", plan.getPlanId()
                ));
                delegationMsg.setTimestamp(System.currentTimeMillis());

                communicationBus.sendMessage(delegationMsg);
            }
        }

        return plan;
    }

    // ==================== Consensus & Decision Making ====================

    /**
     * Conduct consensus on multiple proposals
     */
    public Map<String, Object> conductConsensus(String topic, List<Map<String, Object>> proposals) {
        log.info("Conducting consensus on topic: {} with {} proposals", topic, proposals.size());

        Map<String, Object> consensus = new HashMap<>();
        consensus.put("topic", topic);
        consensus.put("proposalCount", proposals.size());
        consensus.put("votedProposal", proposals.isEmpty() ? null : proposals.get(0));
        consensus.put("confidence", 0.85);
        consensus.put("timestamp", System.currentTimeMillis());

        // Get communication agent to facilitate
        List<Agent> commAgents = getAgentsByRole("COMMUNICATION");
        if (!commAgents.isEmpty()) {
            CommunicationAgent commAgent = (CommunicationAgent) commAgents.get(0);
            List<String> agentIds = registeredAgents.keySet().stream()
                .filter(id -> !id.equals(commAgent.getAgentId()))
                .limit(5)
                .collect(Collectors.toList());
            commAgent.startNegotiation(topic, agentIds);
        }

        return consensus;
    }

    // ==================== Background Processes ====================

    /**
     * Start health monitoring
     */
    private void startHealthMonitoring() {
        schedulerExecutor.scheduleAtFixedRate(() -> {
            try {
                checkAgentHealth();
                updateSystemHealthScore();
            } catch (Exception e) {
                log.error("Error in health monitoring: {}", e.getMessage(), e);
            }
        }, 10, AGENT_IDLE_CHECK_INTERVAL_MS, TimeUnit.MILLISECONDS);
    }

    /**
     * Start task processing
     */
    private void startTaskProcessing() {
        agentExecutor.submit(() -> {
            while (isRunning.get()) {
                try {
                    CoordinationTask task = taskQueue.poll();
                    if (task != null) {
                        processCoordinationTask(task);
                    } else {
                        Thread.sleep(100);
                    }
                } catch (Exception e) {
                    log.error("Error processing task: {}", e.getMessage(), e);
                }
            }
        });
    }

    /**
     * Check health of all agents
     */
    private void checkAgentHealth() {
        List<String> idleAgents = registeredAgents.values().stream()
            .filter(Agent::isIdleExpired)
            .map(Agent::getAgentId)
            .collect(Collectors.toList());

        for (String agentId : idleAgents) {
            log.info("Terminating idle agent: {}", agentId);
            terminateAgent(agentId);

            // Respawn if critical role
            Agent agent = registeredAgents.get(agentId);
            if (agent != null) {
                String role = agent.getAgentRole();
                if (Arrays.asList("PLANNER", "EXECUTOR", "MEMORY").contains(role)) {
                    spawnReplacementAgent(role);
                }
            }
        }
    }

    /**
     * Update system health score
     */
    private void updateSystemHealthScore() {
        int totalAgents = registeredAgents.size();
        int activeAgents = (int) registeredAgents.values().stream()
            .filter(Agent::isActive)
            .count();

        long totalTasks = totalTasksProcessed;
        long failedTasks = failedTaskCompletion;

        double agentHealth = totalAgents > 0 ? (double) activeAgents / totalAgents : 0.0;
        double taskHealth = totalTasks > 0 ? 1.0 - ((double) failedTasks / totalTasks) : 1.0;

        systemHealthScore = (agentHealth * 0.5) + (taskHealth * 0.5);

        log.debug("System health: {:.2f} (Agents: {}/{}, Task success: {:.2f})",
            systemHealthScore, activeAgents, totalAgents, taskHealth);
    }

    /**
     * Process agent messages
     */
    private void processAgentMessages(Agent agent) {
        while (isRunning.get() && agent.isActive()) {
            try {
                AgentMessage message = communicationBus.waitMessage(agent.getAgentId(), 1000);
                if (message != null) {
                    agent.receiveMessage(message);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.error("Error processing message for agent {}: {}", agent.getAgentId(), e.getMessage(), e);
            }
        }
    }

    /**
     * Process coordination task
     */
    private void processCoordinationTask(CoordinationTask task) {
        try {
            log.info("Processing coordination task: {}", task.getTaskId());
            
            if ("PLAN_CREATION".equals(task.getTaskType())) {
                distributePlan((String) task.getParameters().get("goal"), 
                    (Map<String, Object>) task.getParameters().get("context"));
                successfulTaskCompletion++;
            } else if ("CONSENSUS".equals(task.getTaskType())) {
                conductConsensus((String) task.getParameters().get("topic"),
                    (List<Map<String, Object>>) task.getParameters().get("proposals"));
                successfulTaskCompletion++;
            }
        } catch (Exception e) {
            log.error("Error processing task {}: {}", task.getTaskId(), e.getMessage(), e);
            failedTaskCompletion++;
        }
    }

    /**
     * Spawn replacement agent for critical role
     */
    private void spawnReplacementAgent(String role) {
        Agent agent = switch (role) {
            case "PLANNER" -> new PlannerAgent("planner_" + UUID.randomUUID().toString().substring(0, 6));
            case "EXECUTOR" -> new ExecutionAgent("executor_" + UUID.randomUUID().toString().substring(0, 6));
            case "MEMORY" -> new MemoryAgent("memory_" + UUID.randomUUID().toString().substring(0, 6));
            default -> null;
        };

        if (agent != null) {
            spawnAgent(agent);
        }
    }

    // ==================== Status & Monitoring ====================

    /**
     * Get coordinator status
     */
    public Map<String, Object> getCoordinatorStatus() {
        return Map.of(
            "coordinatorId", coordinatorId,
            "activeAgents", registeredAgents.size(),
            "activePlans", activePlans.size(),
            "totalTasksProcessed", totalTasksProcessed,
            "successfulTasks", successfulTaskCompletion,
            "failedTasks", failedTaskCompletion,
            "systemHealth", systemHealthScore,
            "isRunning", isRunning.get(),
            "communicationStatus", communicationBus.getCommunicationStatus()
        );
    }

    /**
     * Get detailed agent status
     */
    public List<Map<String, Object>> getDetailedAgentStatus() {
        return registeredAgents.values().stream()
            .map(Agent::getAgentStatus)
            .collect(Collectors.toList());
    }

    /**
     * Get active plan status
     */
    public Map<String, Object> getPlanStatus(String planId) {
        ExecutionPlan plan = activePlans.get(planId);
        if (plan != null) {
            return plan.getSummary();
        }
        return null;
    }

    // ==================== Shutdown ====================

    /**
     * Graceful shutdown
     */
    public void shutdown() {
        log.info("Shutting down MultiAgentCoordinator");
        isRunning.set(false);

        // Shutdown all agents
        for (Agent agent : registeredAgents.values()) {
            agent.shutdown();
        }

        // Shutdown executors
        schedulerExecutor.shutdown();
        agentExecutor.shutdown();
        communicationBus.shutdown();

        try {
            if (!schedulerExecutor.awaitTermination(30, TimeUnit.SECONDS)) {
                schedulerExecutor.shutdownNow();
            }
            if (!agentExecutor.awaitTermination(30, TimeUnit.SECONDS)) {
                agentExecutor.shutdownNow();
            }
        } catch (InterruptedException e) {
            schedulerExecutor.shutdownNow();
            agentExecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }

        log.info("MultiAgentCoordinator shutdown complete");
    }

    // ==================== Coordination Context ====================

    /**
     * Context for tracking plan coordination
     */
    private static class CoordinationContext {
        private final ExecutionPlan plan;
        private final long startTime;
        private Map<Integer, String> stepResults;

        public CoordinationContext(ExecutionPlan plan) {
            this.plan = plan;
            this.startTime = System.currentTimeMillis();
            this.stepResults = new ConcurrentHashMap<>();
        }

        public void recordStepResult(Integer stepNumber, String result) {
            stepResults.put(stepNumber, result);
        }

        public Map<Integer, String> getStepResults() {
            return new HashMap<>(stepResults);
        }
    }

    // ==================== Coordination Task ====================

    /**
     * Task for coordination queue
     */
    public static class CoordinationTask {
        private final String taskId;
        private final String taskType;
        private final String description;
        private final Map<String, Object> parameters;
        private final int priority;
        private final long createdAt;

        public CoordinationTask(String taskType, String description, Map<String, Object> parameters, int priority) {
            this.taskId = UUID.randomUUID().toString();
            this.taskType = taskType;
            this.description = description;
            this.parameters = new HashMap<>(parameters);
            this.priority = priority;
            this.createdAt = System.currentTimeMillis();
        }

        // Getters
        public String getTaskId() { return taskId; }
        public String getTaskType() { return taskType; }
        public String getDescription() { return description; }
        public Map<String, Object> getParameters() { return new HashMap<>(parameters); }
        public int getPriority() { return priority; }
        public long getCreatedAt() { return createdAt; }
    }
}
