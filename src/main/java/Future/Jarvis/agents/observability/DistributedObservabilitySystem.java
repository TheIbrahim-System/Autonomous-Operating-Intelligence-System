package Future.Jarvis.agents.observability;

import Future.Jarvis.agents.framework.communication.AgentMessage;
import Future.Jarvis.agents.framework.planning.ExecutionPlan;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Distributed Observability System for Multi-Agent Systems
 * Provides comprehensive tracing and monitoring of all agent activities.
 * 
 * Tracks:
 * - Agent conversations and messages
 * - Delegation chains and task flow
 * - Planning graphs and decision making
 * - Reasoning traces and cognitive processes
 * - Consensus decisions and negotiations
 * - Execution timelines and performance
 */
@Slf4j
public class DistributedObservabilitySystem {

    private final String observabilityId;
    
    // Tracing collections
    private final Map<String, AgentConversation> conversations;
    private final Map<String, DelegationChain> delegationChains;
    private final Map<String, PlanningTrace> planningTraces;
    private final Map<String, ExecutionTimeline> executionTimelines;
    private final Map<String, ConsensusTrace> consensusTraces;
    
    // Metrics aggregation
    private final MetricsCollector metricsCollector;
    
    // Tracing configuration
    private volatile boolean traceEnabled;
    private volatile int maxTraceSize;

    public DistributedObservabilitySystem() {
        this.observabilityId = "OBSERVABILITY_" + UUID.randomUUID().toString().substring(0, 8);
        this.conversations = new ConcurrentHashMap<>();
        this.delegationChains = new ConcurrentHashMap<>();
        this.planningTraces = new ConcurrentHashMap<>();
        this.executionTimelines = new ConcurrentHashMap<>();
        this.consensusTraces = new ConcurrentHashMap<>();
        this.metricsCollector = new MetricsCollector();
        this.traceEnabled = true;
        this.maxTraceSize = 10000;

        log.info("Distributed Observability System initialized: {}", observabilityId);
    }

    // ==================== Agent Conversations ====================

    /**
     * Trace agent conversation
     */
    public void traceConversation(AgentMessage message) {
        if (!traceEnabled) return;

        String conversationId = getConversationId(message.getSenderId(), message.getRecipientId());
        AgentConversation conv = conversations.computeIfAbsent(conversationId, k -> 
            new AgentConversation(k, message.getSenderId(), message.getRecipientId())
        );

        conv.addMessage(message);
        metricsCollector.recordMessage(message);

        if (conversations.size() > maxTraceSize) {
            cleanOldConversations();
        }
    }

    /**
     * Get conversation history
     */
    public List<AgentMessage> getConversationHistory(String agentId1, String agentId2, int limit) {
        String conversationId = getConversationId(agentId1, agentId2);
        AgentConversation conv = conversations.get(conversationId);
        if (conv != null) {
            return conv.getMessages(limit);
        }
        return Collections.emptyList();
    }

    private String getConversationId(String agent1, String agent2) {
        return agent1.compareTo(agent2) < 0 ? 
            agent1 + "_" + agent2 : agent2 + "_" + agent1;
    }

    // ==================== Delegation Chains ====================

    /**
     * Trace task delegation
     */
    public void traceDelegation(String delegatorId, String delegateeId, String taskId, Map<String, Object> taskData) {
        if (!traceEnabled) return;

        DelegationChain chain = delegationChains.computeIfAbsent(taskId, k -> 
            new DelegationChain(k)
        );

        DelegationChain.DelegationHop hop = new DelegationChain.DelegationHop(
            delegatorId, delegateeId, taskData, System.currentTimeMillis()
        );

        chain.addHop(hop);
        metricsCollector.recordDelegation(delegatorId, delegateeId);
    }

    /**
     * Get delegation chain
     */
    public DelegationChain getDelegationChain(String taskId) {
        return delegationChains.get(taskId);
    }

    /**
     * Get all delegation chains
     */
    public Collection<DelegationChain> getAllDelegationChains() {
        return new ArrayList<>(delegationChains.values());
    }

    // ==================== Planning Traces ====================

    /**
     * Trace plan creation
     */
    public void tracePlanCreation(ExecutionPlan plan, String plannerAgentId) {
        if (!traceEnabled) return;

        PlanningTrace trace = new PlanningTrace(plan.getPlanId(), plan.getGoalDescription(), plannerAgentId);
        trace.setDecompositionSteps(plan.getSteps());
        trace.setCreatedAt(System.currentTimeMillis());

        planningTraces.put(plan.getPlanId(), trace);
        metricsCollector.recordPlanCreation(plan);
    }

    /**
     * Trace plan modification
     */
    public void tracePlanModification(String planId, String reason, String modifiedBy) {
        if (!traceEnabled) return;

        PlanningTrace trace = planningTraces.get(planId);
        if (trace != null) {
            trace.recordModification(reason, modifiedBy, System.currentTimeMillis());
        }
    }

    /**
     * Get planning trace
     */
    public PlanningTrace getPlanningTrace(String planId) {
        return planningTraces.get(planId);
    }

    // ==================== Execution Timelines ====================

    /**
     * Record execution start
     */
    public void recordExecutionStart(String planId, String stepNumber, String agentId) {
        if (!traceEnabled) return;

        ExecutionTimeline timeline = executionTimelines.computeIfAbsent(planId, k -> 
            new ExecutionTimeline(k)
        );

        ExecutionTimeline.ExecutionEvent event = new ExecutionTimeline.ExecutionEvent(
            "START", stepNumber, agentId, System.currentTimeMillis()
        );

        timeline.addEvent(event);
    }

    /**
     * Record execution completion
     */
    public void recordExecutionCompletion(String planId, String stepNumber, String agentId, String result) {
        if (!traceEnabled) return;

        ExecutionTimeline timeline = executionTimelines.get(planId);
        if (timeline != null) {
            ExecutionTimeline.ExecutionEvent event = new ExecutionTimeline.ExecutionEvent(
                "COMPLETE", stepNumber, agentId, System.currentTimeMillis()
            );
            event.setResult(result);
            timeline.addEvent(event);
            metricsCollector.recordStepCompletion(stepNumber);
        }
    }

    /**
     * Get execution timeline
     */
    public ExecutionTimeline getExecutionTimeline(String planId) {
        return executionTimelines.get(planId);
    }

    // ==================== Consensus Traces ====================

    /**
     * Trace consensus process
     */
    public void traceConsensus(String consensusId, String topic, List<String> participants) {
        if (!traceEnabled) return;

        ConsensusTrace trace = new ConsensusTrace(consensusId, topic, participants);
        consensusTraces.put(consensusId, trace);
    }

    /**
     * Record consensus proposal
     */
    public void recordConsensusProposal(String consensusId, String proposerId, Map<String, Object> proposal) {
        if (!traceEnabled) return;

        ConsensusTrace trace = consensusTraces.get(consensusId);
        if (trace != null) {
            ConsensusTrace.Proposal p = new ConsensusTrace.Proposal(proposerId, proposal);
            trace.addProposal(p);
        }
    }

    /**
     * Record consensus decision
     */
    public void recordConsensusDecision(String consensusId, Map<String, Object> decision, Double confidence) {
        if (!traceEnabled) return;

        ConsensusTrace trace = consensusTraces.get(consensusId);
        if (trace != null) {
            trace.setFinalDecision(decision, confidence, System.currentTimeMillis());
            metricsCollector.recordConsensus(confidence);
        }
    }

    /**
     * Get consensus trace
     */
    public ConsensusTrace getConsensusTrace(String consensusId) {
        return consensusTraces.get(consensusId);
    }

    // ==================== System Observability ====================

    /**
     * Get comprehensive observability report
     */
    public Map<String, Object> getObservabilityReport() {
        return Map.of(
            "observabilityId", observabilityId,
            "traceEnabled", traceEnabled,
            "conversations", conversations.size(),
            "delegationChains", delegationChains.size(),
            "planningTraces", planningTraces.size(),
            "executionTimelines", executionTimelines.size(),
            "consensusTraces", consensusTraces.size(),
            "metrics", metricsCollector.getAggregateMetrics()
        );
    }

    /**
     * Get performance metrics
     */
    public Map<String, Object> getPerformanceMetrics() {
        return metricsCollector.getPerformanceMetrics();
    }

    /**
     * Get agent communication graph
     */
    public Map<String, Object> getCommunicationGraph() {
        Map<String, Set<String>> graph = new HashMap<>();
        
        conversations.forEach((convId, conv) -> {
            graph.computeIfAbsent(conv.getAgent1(), k -> new HashSet<>()).add(conv.getAgent2());
            graph.computeIfAbsent(conv.getAgent2(), k -> new HashSet<>()).add(conv.getAgent1());
        });

        return Map.of(
            "nodes", graph.keySet(),
            "edges", graph,
            "conversationCount", conversations.size()
        );
    }

    /**
     * Clean old traces
     */
    private void cleanOldConversations() {
        conversations.values().stream()
            .sorted(Comparator.comparing(AgentConversation::getCreatedAt))
            .limit(conversations.size() - maxTraceSize)
            .forEach(conv -> conversations.remove(conv.getConversationId()));
    }

    // ==================== Inner Classes ====================

    /**
     * Agent Conversation
     */
    @lombok.Data
    public static class AgentConversation {
        private final String conversationId;
        private final String agent1;
        private final String agent2;
        private final List<AgentMessage> messages;
        private final long createdAt;

        public AgentConversation(String conversationId, String agent1, String agent2) {
            this.conversationId = conversationId;
            this.agent1 = agent1;
            this.agent2 = agent2;
            this.messages = Collections.synchronizedList(new ArrayList<>());
            this.createdAt = System.currentTimeMillis();
        }

        public void addMessage(AgentMessage message) {
            messages.add(message);
        }

        public List<AgentMessage> getMessages(int limit) {
            return messages.stream().skip(Math.max(0, messages.size() - limit)).toList();
        }
    }

    /**
     * Delegation Chain
     */
    @lombok.Data
    public static class DelegationChain {
        private final String chainId;
        private final List<DelegationHop> hops;
        private final long createdAt;

        public DelegationChain(String chainId) {
            this.chainId = chainId;
            this.hops = Collections.synchronizedList(new ArrayList<>());
            this.createdAt = System.currentTimeMillis();
        }

        public void addHop(DelegationHop hop) {
            hops.add(hop);
        }

        @lombok.Data
        public static class DelegationHop {
            private final String delegatorId;
            private final String delegateeId;
            private final Map<String, Object> taskData;
            private final long timestamp;
        }
    }

    /**
     * Planning Trace
     */
    @lombok.Data
    public static class PlanningTrace {
        private final String planId;
        private final String goal;
        private final String plannerAgentId;
        private List<ExecutionPlan.PlanStep> decompositionSteps;
        private final List<Modification> modifications;
        private long createdAt;

        public PlanningTrace(String planId, String goal, String plannerAgentId) {
            this.planId = planId;
            this.goal = goal;
            this.plannerAgentId = plannerAgentId;
            this.modifications = Collections.synchronizedList(new ArrayList<>());
        }

        public void recordModification(String reason, String modifiedBy, long timestamp) {
            modifications.add(new Modification(reason, modifiedBy, timestamp));
        }

        @lombok.Data
        public static class Modification {
            private final String reason;
            private final String modifiedBy;
            private final long timestamp;
        }
    }

    /**
     * Execution Timeline
     */
    @lombok.Data
    public static class ExecutionTimeline {
        private final String planId;
        private final List<ExecutionEvent> events;
        private final long createdAt;

        public ExecutionTimeline(String planId) {
            this.planId = planId;
            this.events = Collections.synchronizedList(new ArrayList<>());
            this.createdAt = System.currentTimeMillis();
        }

        public void addEvent(ExecutionEvent event) {
            events.add(event);
        }

        @lombok.Data
        public static class ExecutionEvent {
            private final String eventType;
            private final String stepNumber;
            private final String agentId;
            private final long timestamp;
            private String result;
        }
    }

    /**
     * Consensus Trace
     */
    @lombok.Data
    public static class ConsensusTrace {
        private final String consensusId;
        private final String topic;
        private final List<String> participants;
        private final List<Proposal> proposals;
        private Map<String, Object> finalDecision;
        private Double confidenceLevel;
        private Long completedAt;
        private final long createdAt;

        public ConsensusTrace(String consensusId, String topic, List<String> participants) {
            this.consensusId = consensusId;
            this.topic = topic;
            this.participants = new ArrayList<>(participants);
            this.proposals = Collections.synchronizedList(new ArrayList<>());
            this.createdAt = System.currentTimeMillis();
        }

        public void addProposal(Proposal proposal) {
            proposals.add(proposal);
        }

        public void setFinalDecision(Map<String, Object> decision, Double confidence, Long completedAt) {
            this.finalDecision = new HashMap<>(decision);
            this.confidenceLevel = confidence;
            this.completedAt = completedAt;
        }

        @lombok.Data
        public static class Proposal {
            private final String proposerId;
            private final Map<String, Object> proposal;
            private final long timestamp;

            public Proposal(String proposerId, Map<String, Object> proposal) {
                this.proposerId = proposerId;
                this.proposal = new HashMap<>(proposal);
                this.timestamp = System.currentTimeMillis();
            }
        }
    }

    /**
     * Metrics Collector
     */
    @Slf4j
    private static class MetricsCollector {
        private final Map<String, Long> messageCountByType;
        private final Map<String, Long> agentInteractions;
        private volatile long totalPlansCreated;
        private volatile long totalStepsCompleted;
        private volatile long totalConsensusDecisions;
        private volatile Double avgConsensusConfidence;

        public MetricsCollector() {
            this.messageCountByType = new ConcurrentHashMap<>();
            this.agentInteractions = new ConcurrentHashMap<>();
            this.totalPlansCreated = 0;
            this.totalStepsCompleted = 0;
            this.totalConsensusDecisions = 0;
            this.avgConsensusConfidence = 0.0;
        }

        public void recordMessage(AgentMessage message) {
            messageCountByType.merge(message.getMessageType(), 1L, Long::sum);
        }

        public void recordDelegation(String from, String to) {
            String key = from + "_" + to;
            agentInteractions.merge(key, 1L, Long::sum);
        }

        public void recordPlanCreation(ExecutionPlan plan) {
            totalPlansCreated++;
        }

        public void recordStepCompletion(String stepId) {
            totalStepsCompleted++;
        }

        public void recordConsensus(Double confidence) {
            totalConsensusDecisions++;
            avgConsensusConfidence = confidence; // Simplified averaging
        }

        public Map<String, Object> getAggregateMetrics() {
            return Map.of(
                "totalMessages", messageCountByType.values().stream().mapToLong(Long::longValue).sum(),
                "messageTypes", new HashMap<>(messageCountByType),
                "agentInteractions", new HashMap<>(agentInteractions),
                "plansCreated", totalPlansCreated,
                "stepsCompleted", totalStepsCompleted,
                "consensusDecisions", totalConsensusDecisions,
                "avgConsensusConfidence", avgConsensusConfidence
            );
        }

        public Map<String, Object> getPerformanceMetrics() {
            long totalMessages = messageCountByType.values().stream().mapToLong(Long::longValue).sum();
            return Map.of(
                "totalMessages", totalMessages,
                "plansPerMessage", totalMessages > 0 ? 
                    (double) totalPlansCreated / totalMessages : 0.0,
                "stepsPerPlan", totalPlansCreated > 0 ? 
                    (double) totalStepsCompleted / totalPlansCreated : 0.0,
                "consensusQuality", avgConsensusConfidence
            );
        }
    }
}
