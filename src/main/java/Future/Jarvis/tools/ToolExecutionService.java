package Future.Jarvis.tools;

import org.springframework.stereotype.Service;

@Service
public class ToolExecutionService {
    public String health() {
        return "tool-layer-ready";
    }
}
