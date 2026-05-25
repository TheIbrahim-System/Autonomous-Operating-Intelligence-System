package Future.Jarvis.agents.specialized;

import Future.Jarvis.agents.framework.Agent;
import Future.Jarvis.agents.framework.AgentMessageHandler;
import Future.Jarvis.agents.framework.communication.AgentMessage;
import Future.Jarvis.agents.framework.planning.ExecutionPlan;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.stream.IntStream;

/**
 * Planner Agent
 * Responsible for goal decomposition, task sequencing, and execution planning.
 * 
 * Capabilities:
 * - Break complex goals into sub-tasks
 * - Identify task dependencies
 * - Sequence execution steps
 * - Estimate resource requirements
 * - Handle plan modification and replanning
 */
@Slf4j
public class PlannerAgent extends Agent {

    private List<ExecutionPlan> completedPlans;
    private Map<String, List<String>> taskDependencies;
    private Map<String, Double> agentCapabilityScores;

    public PlannerAgent(String agentId) {
        super(agentId, "PLANNER", "Goal Decomposition & Planning");
        this.completedPlans = new ArrayList<>();
        this.taskDependencies = new HashMap<>();
        this.agentCapabilityScores = new HashMap<>();
        setupMessageHandlers();
    }

    /**
     * Setup message handlers
     */
    private void setupMessageHandlers() {
        messageHandlers.put("PLAN_REQUEST", message -> {
            log.info("Planner received planning request");
            String goal = (String) message.getPayload().get("goal");
            Map<String, Object> context = (Map<String, Object>) message.getPayload().get("context");
            ExecutionPlan plan = createPlan(goal, context);
            recordActivity();
        });

        messageHandlers.put("REPLAN_REQUEST", message -> {
            log.info("Planner received replanning request");
            String failedStepId = (String) message.getPayload().get("failedStepId");
            // Replan logic here
            recordActivity();
        });

        messageHandlers.put("CAPABILITY_UPDATE", message -> {
            log.info("Planner received capability update");
            String agentId = (String) message.getPayload().get("agentId");
            Double capability = ((Number) message.getPayload().get("capability")).doubleValue();
            agentCapabilityScores.put(agentId, capability);
            recordActivity();
        });
    }

    /**
     * Create execution plan from goal
     */
    public ExecutionPlan createPlan(String goal, Map<String, Object> context) {
        recordActivity();
        
        log.info("Creating plan for goal: {}", goal);

        ExecutionPlan plan = ExecutionPlan.builder()
            .planId(UUID.randomUUID().toString())
            .goalDescription(goal)
            .primaryAgentId(agentId)
            .context(new HashMap<>(context))
            .status(ExecutionPlan.PlanStatus.CREATED)
            .currentStepIndex(0)
            .progressPercentage(0.0)
            .createdAt(System.currentTimeMillis())
            .decompositionStrategy("HIERARCHICAL")
            .build();

        // Decompose goal into steps
        List<ExecutionPlan.PlanStep> steps = decomposeGoal(goal, context);
        plan.setSteps(steps);
        plan.setStatus(ExecutionPlan.PlanStatus.DECOMPOSED);

        // Identify dependencies
        analyzeDependencies(plan);

        // Assign agents to steps
        assignAgentsToSteps(plan);

        plan.setStatus(ExecutionPlan.PlanStatus.READY);
        memoryContext.recordExperience(
            Future.Jarvis.agents.framework.memory.AgentMemoryContext.ExperienceRecord.builder()
                .experienceId(UUID.randomUUID().toString())
                .agentId(agentId)
                .actionTaken("CREATE_PLAN")
                .outcome(plan.getSummary())
                .successScore(1.0)
                .context(goal)
                .timestamp(System.currentTimeMillis())
                .build()
        );

        return plan;
    }

    /**
     * Decompose goal into actionable steps
     */
    private List<ExecutionPlan.PlanStep> decomposeGoal(String goal, Map<String, Object> context) {
        List<ExecutionPlan.PlanStep> steps = new ArrayList<>();

        // Example decomposition logic
        String[] keywords = goal.toLowerCase().split(" ");
        int stepCount = Math.max(3, Math.min(10, keywords.length));

        IntStream.range(0, stepCount).forEach(i -> {
            ExecutionPlan.PlanStep step = ExecutionPlan.PlanStep.builder()
                .stepNumber(i + 1)
                .stepDescription("Execute step " + (i + 1) + " for goal: " + goal)
                .actionType(getActionType(i, stepCount))
                .parameters(new HashMap<>())
                .dependsOnSteps(new ArrayList<>())
                .estimatedDurationMs(5000L + (i * 1000))
                .status(ExecutionPlan.ExecutionStatus.PENDING)
                .build();

            if (i > 0) {
                step.getDependsOnSteps().add(i);
            }

            steps.add(step);
        });

        return steps;
    }

    /**
     * Determine action type based on position
     */
    private String getActionType(int index, int total) {
        if (index < total / 3) return "RESEARCH";
        if (index < 2 * total / 3) return "REASONING";
        return "EXECUTION";
    }

    /**
     * Analyze task dependencies
     */
    private void analyzeDependencies(ExecutionPlan plan) {
        // Build dependency graph
        for (ExecutionPlan.PlanStep step : plan.getSteps()) {
            List<String> deps = new ArrayList<>();
            step.getDependsOnSteps().forEach(depNum -> deps.add("STEP_" + depNum));
            taskDependencies.put("STEP_" + step.getStepNumber(), deps);
        }
    }

    /**
     * Assign agents to steps based on capability
     */
    private void assignAgentsToSteps(ExecutionPlan plan) {
        List<String> availableAgents = new ArrayList<>(agentCapabilityScores.keySet());
        
        plan.getSteps().forEach(step -> {
            String assignedAgent = availableAgents.isEmpty() ? 
                agentId : 
                availableAgents.get((int) (Math.random() * availableAgents.size()));
            step.setAssignedAgentId(assignedAgent);
        });

        plan.setInvolvedAgents(new ArrayList<>(agentCapabilityScores.keySet()));
    }

    /**
     * Get all completed plans
     */
    public List<ExecutionPlan> getCompletedPlans() {
        return new ArrayList<>(completedPlans);
    }

    /**
     * Record plan completion
     */
    public void recordPlanCompletion(ExecutionPlan plan, String status) {
        plan.setCompletedAt(System.currentTimeMillis());
        plan.setCompletionStatus(status);
        completedPlans.add(plan);
        log.info("Plan completed: {} with status: {}", plan.getPlanId(), status);
    }

    @Override
    public Map<String, Object> reason(Map<String, Object> context) {
        recordActivity();
        String goal = (String) context.get("goal");
        ExecutionPlan plan = createPlan(goal, context);
        return plan.getSummary();
    }

    @Override
    public void execute(ExecutionPlan plan) {
        recordActivity();
        log.info("Planner executing plan: {}", plan.getPlanId());
        plan.setStatus(ExecutionPlan.PlanStatus.EXECUTING);
        executionCount++;
    }

    @Override
    public Map<String, Object> reflect() {
        recordActivity();
        int totalPlans = completedPlans.size();
        long successfulPlans = completedPlans.stream()
            .filter(p -> "SUCCESS".equals(p.getCompletionStatus()))
            .count();

        successRate = totalPlans > 0 ? (double) successfulPlans / totalPlans : 0.0;

        return Map.of(
            "agentId", agentId,
            "totalPlansCreated", totalPlans,
            "successfulPlans", successfulPlans,
            "successRate", successRate,
            "knownCapabilities", agentCapabilityScores.size()
        );
    }

    @Override
    protected void onInitialize() {
        log.info("PlannerAgent initializing");
    }

    @Override
    protected void onActivate() {
        log.info("PlannerAgent activated");
    }

    @Override
    protected void onDeactivate() {
        log.info("PlannerAgent deactivated");
    }

    @Override
    protected void onShutdown() {
        log.info("PlannerAgent shutting down");
    }
}
