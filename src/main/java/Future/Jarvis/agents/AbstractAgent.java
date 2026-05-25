package Future.Jarvis.agents;

import Future.Jarvis.ai.AiProvider;
import Future.Jarvis.memory.MemoryService;
import Future.Jarvis.tools.Tool;

import java.util.List;

public abstract class AbstractAgent implements Agent {
    protected AiProvider aiProvider;
    protected MemoryService memoryService;
    protected List<Tool> tools;

    @Override
    public void setAIProvider(AiProvider aiProvider) {
        this.aiProvider = aiProvider;
    }

    @Override
    public void setMemoryService(MemoryService memoryService) {
        this.memoryService = memoryService;
    }

    @Override
    public void setTools(List<Tool> tools) {
        this.tools = tools;
    }
}
