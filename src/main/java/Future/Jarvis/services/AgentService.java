package Future.Jarvis.services;

import Future.Jarvis.agents.AgentAction;
import Future.Jarvis.agents.AgentCommandParser;
import Future.Jarvis.ai.ContextualAiEnhancer;
import Future.Jarvis.ai.FeedbackLoopSystem;
import Future.Jarvis.ai.StructuredAiResponse;
import Future.Jarvis.dtos.AgentResultDto;
import Future.Jarvis.dtos.TaskDto;
import Future.Jarvis.memory.CognitiveMemoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Enhanced Agent service that coordinates:
 * - Cognitive memory management
 * - Contextual AI processing
 * - Multi-step task execution
 * - User profile intelligence
 * - Feedback loop learning
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentService {

    private final AiService aiService;
    private final TaskService taskService;
    private final AgentCommandParser commandParser;
    private final CognitiveMemoryService cognitiveMemoryService;
    private final ContextualAiEnhancer contextualAiEnhancer;
    private final FeedbackLoopSystem feedbackLoopSystem;
    private final MultiStepTaskExecutionEngine multiStepExecutionEngine;
    private final UserProfileIntelligenceService userProfileService;

    /**
     * Main entry point: Process user input with full cognitive enhancement.
     */
    public AgentResultDto process(String input, Long userId) {
        String userIdStr = userId.toString();
        log.info("Cognitive agent processing input for user={}", userId);

        try {
            // Update user profile with this interaction
            userProfileService.updateProfile(userIdStr, "agent_interaction",
                Map.of("input", input, "timestamp", System.currentTimeMillis()));

            // Get AI response with full context
            StructuredAiResponse aiResponse = contextualAiEnhancer.askAiWithContext(userIdStr, input);

            log.info("AI Response for user={}: action={}", userId, aiResponse.action());

            // Execute action
            AgentResultDto result = executeAction(aiResponse, userId);

            // Record feedback for learning
            boolean wasSuccessful = result.action().equals(aiResponse.action()) &&
                                   !result.message().contains("error") &&
                                   !result.message().contains("failed");

            feedbackLoopSystem.recordFeedback(userIdStr, input, aiResponse, result.message(), wasSuccessful);

            // Store successful interaction patterns
            if (wasSuccessful) {
                cognitiveMemoryService.storeSemantic(userIdStr,
                    "Successful interaction pattern: " + input + " -> " + aiResponse.action(),
                    Map.of("pattern", "successful_interaction", "confidence", 0.9));
            }

            return result;

        } catch (Exception ex) {
            log.error("Error in cognitive agent processing for user={}: {}", userId, ex.getMessage());

            // Record failure feedback
            feedbackLoopSystem.recordFeedback(userIdStr, input,
                StructuredAiResponse.unknown(ex.getMessage()), ex.getMessage(), false);

            String fallback = "An error occurred processing your request. Please try again.";
            return new AgentResultDto(AgentAction.UNKNOWN.name(), fallback, null);
        }
    }

    /**
     * Executes complex multi-step tasks.
     */
    public AgentResultDto processComplexTask(String input, Long userId) {
        log.info("Processing complex multi-step task for user={}: {}", userId, input);

        var result = multiStepExecutionEngine.executeComplexTask(userId.toString(), input, Map.of());

        return new AgentResultDto(
            "COMPLEX_TASK",
            result.isSuccess() ? result.getFinalResult() : "Task execution failed: " + result.getFinalResult(),
            null
        );
    }

    /**
     * Executes the action suggested by the AI.
     */
    private AgentResultDto executeAction(StructuredAiResponse aiResponse, Long userId) {
        try {
            AgentAction action = parseAction(aiResponse.action());

            if (action == AgentAction.CREATE_TASK) {
                return handleCreateTask(aiResponse, userId);
            }

            if (action == AgentAction.SHOW_TASKS) {
                return handleShowTasks(userId);
            }

            // Fallback to unknown
            return handleUnknownAction(aiResponse);

        } catch (Exception ex) {
            log.error("Error executing action {} for user={}: {}", aiResponse.action(), userId, ex.getMessage());
            String fallback = "An error occurred processing your request. Please try again.";
            return new AgentResultDto(AgentAction.UNKNOWN.name(), fallback, null);
        }
    }

    /**
     * Handles CREATE_TASK action with cognitive enhancements.
     */
    private AgentResultDto handleCreateTask(StructuredAiResponse aiResponse, Long userId) {
        String title = aiResponse.title();

        if (title == null || title.isBlank()) {
            log.warn("CREATE_TASK requested but no title provided for user={}", userId);
            return new AgentResultDto(
                    AgentAction.CREATE_TASK.name(),
                    "I need a task title to create a task. Can you provide one?",
                    null
            );
        }

        try {
            TaskDto taskDto = new TaskDto();
            taskDto.setTitle(title);
            taskDto.setDescription("");
            taskService.createTask(taskDto, userId);

            String message = "Task created: " + title;
            log.info("Task created for user={}: {}", userId, title);

            // Store task creation pattern
            cognitiveMemoryService.storeLongTerm(userId.toString(),
                "Created task: " + title,
                Map.of("task_title", title, "action", "task_creation"));

            return new AgentResultDto(AgentAction.CREATE_TASK.name(), message, null);
        } catch (Exception ex) {
            log.error("Failed to create task for user={}: {}", userId, ex.getMessage());
            return new AgentResultDto(
                    AgentAction.CREATE_TASK.name(),
                    "Failed to create task: " + ex.getMessage(),
                    null
            );
        }
    }

    /**
     * Handles SHOW_TASKS action.
     */
    private AgentResultDto handleShowTasks(Long userId) {
        try {
            var tasks = taskService.getTaskByUser(userId);
            String message = tasks.isEmpty() ? "No tasks found" : "Here are your tasks";
            log.info("Retrieved {} tasks for user={}", tasks.size(), userId);

            return new AgentResultDto(AgentAction.SHOW_TASKS.name(), message, tasks);
        } catch (Exception ex) {
            log.error("Failed to retrieve tasks for user={}: {}", userId, ex.getMessage());
            return new AgentResultDto(
                    AgentAction.SHOW_TASKS.name(),
                    "Failed to retrieve tasks: " + ex.getMessage(),
                    null
            );
        }
    }

    /**
     * Handles unknown actions.
     */
    private AgentResultDto handleUnknownAction(StructuredAiResponse aiResponse) {
        String reason = aiResponse.reasoning() != null ? aiResponse.reasoning() : "Action not recognized";
        String fallback = "I could not safely map the request to a supported action. " + reason;

        return new AgentResultDto(AgentAction.UNKNOWN.name(), fallback, null);
    }

    /**
     * Parses action string to enum.
     */
    private AgentAction parseAction(String actionStr) {
        if (actionStr == null || actionStr.isBlank()) {
            return AgentAction.UNKNOWN;
        }

        try {
            return AgentAction.valueOf(actionStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            log.debug("Unknown action string: {}", actionStr);
            return AgentAction.UNKNOWN;
        }
    }
}

