package Future.Jarvis.agents.specialized;

import Future.Jarvis.agents.framework.Agent;
import Future.Jarvis.agents.framework.planning.ExecutionPlan;
import lombok.extern.slf4j.Slf4j;

import java.util.*;

/**
 * Execution Agent
 * Responsible for tool execution, workflow execution, and action management.
 */
@Slf4j
public class ExecutionAgent extends Agent {

    private Map<String, Object> executedActions;
    private List<String> availableTools;
    private int successfulExecutions;
    private int failedExecutions;

    public ExecutionAgent(String agentId) {
        super(agentId, "EXECUTOR", "Action Execution & Workflow Management");
        this.executedActions = new HashMap<>();
        this.availableTools = new ArrayList<>();
        this.successfulExecutions = 0;
        this.failedExecutions = 0;
        setupMessageHandlers();
        initializeTools();
    }

    private void setupMessageHandlers() {
        messageHandlers.put("EXECUTE_ACTION", message -> {
            log.info("Execution agent received action request");
            String action = (String) message.getPayload().get("action");
            Map<String, Object> params = (Map<String, Object>) message.getPayload().get("parameters");
            executeAction(action, params);
            recordActivity();
        });
    }

    private void initializeTools() {
        availableTools.addAll(Arrays.asList(
            "TOOL_COMPUTE", "TOOL_QUERY", "TOOL_INTEGRATE", "TOOL_TRANSFORM", "TOOL_VALIDATE"
        ));
    }

    public Map<String, Object> executeAction(String action, Map<String, Object> parameters) {
        recordActivity();

        try {
            Map<String, Object> result = new HashMap<>();
            result.put("action", action);
            result.put("parameters", parameters);
            result.put("status", "SUCCESS");
            result.put("timestamp", System.currentTimeMillis());
            
            executedActions.put(UUID.randomUUID().toString(), result);
            successfulExecutions++;
            successRate = (double) successfulExecutions / (successfulExecutions + failedExecutions);

            return result;
        } catch (Exception e) {
            failedExecutions++;
            successRate = (double) successfulExecutions / (successfulExecutions + failedExecutions);
            return Map.of("error", e.getMessage());
        }
    }

    @Override
    public Map<String, Object> reason(Map<String, Object> context) {
        recordActivity();
        String action = (String) context.get("action");
        return executeAction(action, (Map<String, Object>) context.get("parameters"));
    }

    @Override
    public void execute(ExecutionPlan plan) {
        recordActivity();
        executionCount++;
        plan.setStatus(ExecutionPlan.PlanStatus.EXECUTING);
        log.info("Execution agent executing plan: {}", plan.getPlanId());

        for (ExecutionPlan.PlanStep step : plan.getSteps()) {
            if (agentId.equals(step.getAssignedAgentId())) {
                Map<String, Object> result = executeAction(
                    step.getStepDescription(),
                    step.getParameters()
                );
                plan.completeStep(step.getStepNumber(), result.toString());
            }
        }
    }

    @Override
    public Map<String, Object> reflect() {
        recordActivity();
        int totalExecutions = successfulExecutions + failedExecutions;
        return Map.of(
            "agentId", agentId,
            "totalExecutions", totalExecutions,
            "successfulExecutions", successfulExecutions,
            "failedExecutions", failedExecutions,
            "successRate", successRate,
            "availableTools", availableTools.size()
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
