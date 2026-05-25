package Future.Jarvis.agents;

import Future.Jarvis.memory.MemoryService;
import Future.Jarvis.ai.AiProvider; // Assuming AiProvider exists for AI interaction
import Future.Jarvis.tools.Tool; // Assuming a Tool interface exists for agent actions

import java.util.List;
import java.util.Map;

public interface Agent {

    /**
     * Executes a task based on the given input and context.
     * The agent will observe, retrieve memory, think, plan, and then execute actions.
     *
     * @param userId The ID of the user for whom the agent is acting.
     * @param taskInput The initial input or goal for the agent.
     * @param context A map of additional context parameters.
     * @return A result object or string representing the outcome of the agent's execution.
     * @throws Exception if an error occurs during execution.
     */
    String execute(String userId, String taskInput, Map<String, Object> context) throws Exception;

    /**
     * Returns the name of the agent.
     * @return The agent's name.
     */
    String getName();

    /**
     * Returns a description of the agent's capabilities.
     * @return The agent's description.
     */
    String getDescription();

    /**
     * Sets the AI provider for the agent.
     * @param aiProvider The AiProvider instance.
     */
    void setAIProvider(AiProvider aiProvider);

    /**
     * Sets the MemoryService for the agent.
     * @param memoryService The MemoryService instance.
     */
    void setMemoryService(MemoryService memoryService);

    /**
     * Sets the list of tools available to the agent.
     * @param tools A list of Tool instances.
     */
    void setTools(List<Tool> tools);
}
