package Future.Jarvis.agents.safety;

import Future.Jarvis.agents.framework.planning.ExecutionPlan;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Multi-Agent Safety & Control System
 * Ensures safe execution in distributed multi-agent environments.
 * 
 * Key Responsibilities:
 * - Execution permissions and authorization
 * - Inter-agent access controls
 * - Sandboxed action execution
 * - Coordination safety checks
 * - Agent isolation boundaries
 * - Emergency shutdown system
 * - Deadlock and race condition prevention
 */
@Slf4j
public class MultiAgentSafetyController {

    private final String controllerId;
    
    // Execution permissions
    private final Map<String, AgentPermissions> agentPermissions;
    
    // Action execution tracking
    private final Map<String, ActionExecutionRecord> executionLog;
    
    // Safety rules and constraints
    private final List<SafetyRule> safetyRules;
    
    // Resource quotas
    private final Map<String, ResourceQuota> resourceQuotas;
    
    // Deadlock detection
    private final DeadlockDetector deadlockDetector;
    
    // Emergency shutdown state
    private volatile boolean emergencyShutdownActive;
    private volatile String shutdownReason;
    private final AtomicInteger shutdownInitiators;

    // Metrics
    private volatile long permissionDenials;
    private volatile long safetyViolations;
    private volatile long actionsSandboxed;

    public MultiAgentSafetyController() {
        this.controllerId = "SAFETY_" + UUID.randomUUID().toString().substring(0, 8);
        this.agentPermissions = new ConcurrentHashMap<>();
        this.executionLog = new ConcurrentHashMap<>();
        this.safetyRules = Collections.synchronizedList(new ArrayList<>());
        this.resourceQuotas = new ConcurrentHashMap<>();
        this.deadlockDetector = new DeadlockDetector();
        this.emergencyShutdownActive = false;
        this.shutdownInitiators = new AtomicInteger(0);
        this.permissionDenials = 0;
        this.safetyViolations = 0;
        this.actionsSandboxed = 0;

        initializeDefaultSafetyRules();
        log.info("MultiAgentSafetyController initialized: {}", controllerId);
    }

    // ==================== Permission Management ====================

    /**
     * Grant permissions to an agent
     */
    public void grantPermissions(String agentId, String... permissions) {
        AgentPermissions perms = agentPermissions.computeIfAbsent(
            agentId, k -> new AgentPermissions(agentId)
        );

        for (String permission : permissions) {
            perms.grant(permission);
        }

        log.info("Permissions granted to agent {}: {}", agentId, Arrays.toString(permissions));
    }

    /**
     * Revoke permissions from an agent
     */
    public void revokePermissions(String agentId, String... permissions) {
        AgentPermissions perms = agentPermissions.get(agentId);
        if (perms != null) {
            for (String permission : permissions) {
                perms.revoke(permission);
            }
            log.info("Permissions revoked from agent {}: {}", agentId, Arrays.toString(permissions));
        }
    }

    /**
     * Check if agent has permission
     */
    public boolean hasPermission(String agentId, String permission) {
        AgentPermissions perms = agentPermissions.get(agentId);
        if (perms != null && perms.hasPermission(permission)) {
            return true;
        }
        permissionDenials++;
        log.warn("Permission denied for agent {}: {}", agentId, permission);
        return false;
    }

    // ==================== Action Execution Control ====================

    /**
     * Authorize action execution
     */
    public ExecutionAuthorization authorizeAction(String agentId, String actionType, 
                                                  Map<String, Object> actionParams) {
        ExecutionAuthorization auth = new ExecutionAuthorization();
        auth.actionId = UUID.randomUUID().toString();
        auth.agentId = agentId;
        auth.actionType = actionType;

        // Check permissions
        if (!hasPermission(agentId, "EXECUTE_" + actionType)) {
            auth.authorized = false;
            auth.reason = "Permission denied";
            safetyViolations++;
            return auth;
        }

        // Check resource quota
        ResourceQuota quota = resourceQuotas.get(agentId);
        if (quota != null && !quota.canExecuteAction(actionType)) {
            auth.authorized = false;
            auth.reason = "Resource quota exceeded";
            safetyViolations++;
            return auth;
        }

        // Validate against safety rules
        for (SafetyRule rule : safetyRules) {
            if (!rule.evaluate(agentId, actionType, actionParams)) {
                auth.authorized = false;
                auth.reason = "Safety rule violation: " + rule.getRuleName();
                safetyViolations++;
                return auth;
            }
        }

        auth.authorized = true;
        auth.timestamp = System.currentTimeMillis();

        // Log execution
        ActionExecutionRecord record = new ActionExecutionRecord(
            auth.actionId, agentId, actionType, actionParams, auth.authorized, auth.timestamp
        );
        executionLog.put(auth.actionId, record);

        log.info("Action authorized: {} for agent {}", actionType, agentId);
        return auth;
    }

    /**
     * Sandbox action execution
     */
    public Map<String, Object> executeInSandbox(String actionId, String actionType, 
                                               Map<String, Object> parameters) {
        actionsSandboxed++;

        try {
            // Simulate sandboxed execution
            Map<String, Object> result = new HashMap<>();
            result.put("actionId", actionId);
            result.put("status", "EXECUTED_IN_SANDBOX");
            result.put("timestamp", System.currentTimeMillis());
            result.put("resourcesUsed", calculateResourceUsage(parameters));

            log.debug("Action executed in sandbox: {}", actionId);
            return result;
        } catch (Exception e) {
            log.error("Error in sandboxed execution: {}", e.getMessage(), e);
            return Map.of("error", e.getMessage());
        }
    }

    // ==================== Inter-Agent Access Control ====================

    /**
     * Check inter-agent access
     */
    public boolean canAccessAgent(String sourceAgentId, String targetAgentId, String accessType) {
        AgentPermissions perms = agentPermissions.get(sourceAgentId);
        if (perms == null) {
            permissionDenials++;
            return false;
        }

        boolean allowed = perms.hasPermission("ACCESS_" + targetAgentId + "_" + accessType);
        if (!allowed) {
            permissionDenials++;
            log.warn("Inter-agent access denied: {} -> {} ({})", 
                sourceAgentId, targetAgentId, accessType);
        }

        return allowed;
    }

    /**
     * Check memory access
     */
    public boolean canAccessMemory(String agentId, String memoryScope, String accessType) {
        return hasPermission(agentId, "MEMORY_" + memoryScope + "_" + accessType);
    }

    // ==================== Deadlock Detection & Prevention ====================

    /**
     * Register potential deadlock scenario
     */
    public void registerWaitDependency(String agentId, String waitingFor) {
        deadlockDetector.registerDependency(agentId, waitingFor);

        if (deadlockDetector.isDeadlock()) {
            log.error("DEADLOCK DETECTED! Agents: {}", deadlockDetector.getInvolvedAgents());
            triggerEmergencyShutdown("Deadlock detected in agent communication");
        }
    }

    /**
     * Resolve wait dependency
     */
    public void resolveWaitDependency(String agentId) {
        deadlockDetector.removeDependency(agentId);
    }

    // ==================== Coordination Safety ====================

    /**
     * Validate plan execution
     */
    public boolean validatePlan(ExecutionPlan plan) {
        // Check for circular dependencies
        if (hasCyclicDependencies(plan)) {
            log.error("Plan validation failed: Cyclic dependencies detected");
            return false;
        }

        // Check resource requirements
        if (!hasResourcesForPlan(plan)) {
            log.error("Plan validation failed: Insufficient resources");
            return false;
        }

        // Check step permissions
        for (ExecutionPlan.PlanStep step : plan.getSteps()) {
            String assignedAgent = step.getAssignedAgentId();
            String stepAction = step.getActionType();
            
            if (!hasPermission(assignedAgent, "EXECUTE_" + stepAction)) {
                log.error("Plan validation failed: Agent {} lacks permission for {}", 
                    assignedAgent, stepAction);
                return false;
            }
        }

        return true;
    }

    /**
     * Check for cyclic dependencies in plan
     */
    private boolean hasCyclicDependencies(ExecutionPlan plan) {
        // Simplified cycle detection
        return false; // Would implement full DFS-based cycle detection
    }

    /**
     * Check if resources exist for plan
     */
    private boolean hasResourcesForPlan(ExecutionPlan plan) {
        // Simplified resource check
        return true; // Would implement actual resource availability check
    }

    // ==================== Emergency Shutdown ====================

    /**
     * Trigger emergency shutdown
     */
    public synchronized void triggerEmergencyShutdown(String reason) {
        if (!emergencyShutdownActive) {
            emergencyShutdownActive = true;
            shutdownReason = reason;
            log.error("EMERGENCY SHUTDOWN TRIGGERED: {}", reason);
        }
        shutdownInitiators.incrementAndGet();
    }

    /**
     * Get emergency shutdown status
     */
    public Map<String, Object> getEmergencyStatus() {
        return Map.of(
            "emergencyActive", emergencyShutdownActive,
            "reason", shutdownReason != null ? shutdownReason : "NONE",
            "initiators", shutdownInitiators.get()
        );
    }

    /**
     * Cancel emergency shutdown (if conditions improve)
     */
    public synchronized void cancelEmergencyShutdown() {
        if (emergencyShutdownActive) {
            emergencyShutdownActive = false;
            log.info("Emergency shutdown cancelled");
        }
    }

    // ==================== Safety Rules ====================

    /**
     * Add custom safety rule
     */
    public void addSafetyRule(SafetyRule rule) {
        safetyRules.add(rule);
        log.info("Safety rule added: {}", rule.getRuleName());
    }

    /**
     * Initialize default safety rules
     */
    private void initializeDefaultSafetyRules() {
        // Rule: Prevent agents from executing system-critical actions without approval
        addSafetyRule(new SafetyRule() {
            @Override
            public String getRuleName() { return "CRITICAL_ACTION_APPROVAL"; }

            @Override
            public boolean evaluate(String agentId, String actionType, Map<String, Object> params) {
                if (actionType.contains("SHUTDOWN") || actionType.contains("DELETE_DATA")) {
                    return hasPermission(agentId, "CRITICAL_ACTIONS");
                }
                return true;
            }
        });

        // Rule: Prevent resource exhaustion
        addSafetyRule(new SafetyRule() {
            @Override
            public String getRuleName() { return "RESOURCE_EXHAUSTION_PREVENTION"; }

            @Override
            public boolean evaluate(String agentId, String actionType, Map<String, Object> params) {
                Integer estimatedCost = (Integer) params.getOrDefault("estimatedCost", 100);
                return estimatedCost < 1_000_000; // Max cost threshold
            }
        });

        // Rule: Prevent rapid action spam
        addSafetyRule(new SafetyRule() {
            private final Map<String, Long> lastActionTime = new ConcurrentHashMap<>();

            @Override
            public String getRuleName() { return "ACTION_THROTTLING"; }

            @Override
            public boolean evaluate(String agentId, String actionType, Map<String, Object> params) {
                Long last = lastActionTime.get(agentId);
                Long now = System.currentTimeMillis();
                
                if (last != null && (now - last) < 100) { // Min 100ms between actions
                    return false;
                }
                
                lastActionTime.put(agentId, now);
                return true;
            }
        });
    }

    // ==================== Resource Management ====================

    /**
     * Set resource quota for agent
     */
    public void setResourceQuota(String agentId, long maxMemoryMb, int maxConcurrentActions, int maxActionsPerSecond) {
        ResourceQuota quota = new ResourceQuota(agentId, maxMemoryMb, maxConcurrentActions, maxActionsPerSecond);
        resourceQuotas.put(agentId, quota);
        log.info("Resource quota set for agent {}: Memory={}MB, Concurrent={}, Rate={}/sec",
            agentId, maxMemoryMb, maxConcurrentActions, maxActionsPerSecond);
    }

    /**
     * Calculate resource usage for action
     */
    private Map<String, Object> calculateResourceUsage(Map<String, Object> parameters) {
        return Map.of(
            "estimatedMemory", parameters.getOrDefault("dataSize", 0),
            "estimatedCPU", 50,
            "estimatedTime", "100ms"
        );
    }

    // ==================== Monitoring & Statistics ====================

    /**
     * Get safety controller status
     */
    public Map<String, Object> getSafetyStatus() {
        return Map.of(
            "controllerId", controllerId,
            "agentsManaged", agentPermissions.size(),
            "safetyRulesCount", safetyRules.size(),
            "permissionDenials", permissionDenials,
            "safetyViolations", safetyViolations,
            "actionsSandboxed", actionsSandboxed,
            "emergencyShutdownActive", emergencyShutdownActive,
            "executionLogSize", executionLog.size(),
            "deadlockDetector", deadlockDetector.getStatus()
        );
    }

    // ==================== Inner Classes ====================

    /**
     * Execution Authorization
     */
    public static class ExecutionAuthorization {
        public String actionId;
        public String agentId;
        public String actionType;
        public boolean authorized;
        public String reason;
        public long timestamp;

        public Map<String, Object> toMap() {
            return Map.of(
                "actionId", actionId,
                "authorized", authorized,
                "reason", reason != null ? reason : "APPROVED",
                "timestamp", timestamp
            );
        }
    }

    /**
     * Agent Permissions
     */
    private static class AgentPermissions {
        private final String agentId;
        private final Set<String> permissions;

        public AgentPermissions(String agentId) {
            this.agentId = agentId;
            this.permissions = ConcurrentHashMap.newKeySet();
        }

        public void grant(String permission) {
            permissions.add(permission);
        }

        public void revoke(String permission) {
            permissions.remove(permission);
        }

        public boolean hasPermission(String permission) {
            return permissions.contains(permission) || permissions.contains("ADMIN");
        }

        public Set<String> getPermissions() {
            return new HashSet<>(permissions);
        }
    }

    /**
     * Action Execution Record
     */
    private static class ActionExecutionRecord {
        private final String actionId;
        private final String agentId;
        private final String actionType;
        private final Map<String, Object> parameters;
        private final boolean authorized;
        private final long timestamp;

        public ActionExecutionRecord(String actionId, String agentId, String actionType,
                                    Map<String, Object> parameters, boolean authorized, long timestamp) {
            this.actionId = actionId;
            this.agentId = agentId;
            this.actionType = actionType;
            this.parameters = new HashMap<>(parameters);
            this.authorized = authorized;
            this.timestamp = timestamp;
        }
    }

    /**
     * Resource Quota
     */
    private static class ResourceQuota {
        private final String agentId;
        private final long maxMemoryMb;
        private final int maxConcurrentActions;
        private final int maxActionsPerSecond;
        private final AtomicInteger currentConcurrent;
        private final AtomicInteger actionsThisSecond;
        private volatile long lastSecondReset;

        public ResourceQuota(String agentId, long maxMemoryMb, int maxConcurrentActions, int maxActionsPerSecond) {
            this.agentId = agentId;
            this.maxMemoryMb = maxMemoryMb;
            this.maxConcurrentActions = maxConcurrentActions;
            this.maxActionsPerSecond = maxActionsPerSecond;
            this.currentConcurrent = new AtomicInteger(0);
            this.actionsThisSecond = new AtomicInteger(0);
            this.lastSecondReset = System.currentTimeMillis();
        }

        public boolean canExecuteAction(String actionType) {
            // Check concurrent limit
            if (currentConcurrent.get() >= maxConcurrentActions) {
                return false;
            }

            // Check rate limit
            long now = System.currentTimeMillis();
            if (now - lastSecondReset > 1000) {
                actionsThisSecond.set(0);
                lastSecondReset = now;
            }

            return actionsThisSecond.get() < maxActionsPerSecond;
        }

        public void recordAction() {
            currentConcurrent.incrementAndGet();
            actionsThisSecond.incrementAndGet();
        }

        public void completeAction() {
            currentConcurrent.decrementAndGet();
        }
    }

    /**
     * Deadlock Detector
     */
    private static class DeadlockDetector {
        private final Map<String, String> dependencies;

        public DeadlockDetector() {
            this.dependencies = new ConcurrentHashMap<>();
        }

        public void registerDependency(String agentId, String waitingFor) {
            dependencies.put(agentId, waitingFor);
        }

        public void removeDependency(String agentId) {
            dependencies.remove(agentId);
        }

        public boolean isDeadlock() {
            // Simplified cycle detection
            for (String agent : dependencies.keySet()) {
                if (hasCycle(agent, new HashSet<>())) {
                    return true;
                }
            }
            return false;
        }

        private boolean hasCycle(String agent, Set<String> visited) {
            if (visited.contains(agent)) {
                return true;
            }

            String next = dependencies.get(agent);
            if (next == null) {
                return false;
            }

            visited.add(agent);
            return hasCycle(next, visited);
        }

        public Set<String> getInvolvedAgents() {
            return new HashSet<>(dependencies.keySet());
        }

        public Map<String, Object> getStatus() {
            return Map.of(
                "dependencyCount", dependencies.size(),
                "isDeadlock", isDeadlock()
            );
        }
    }

    /**
     * Safety Rule Interface
     */
    public interface SafetyRule {
        String getRuleName();
        boolean evaluate(String agentId, String actionType, Map<String, Object> params);
    }
}
