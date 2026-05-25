package Future.Jarvis.agents;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class AgentCommandParser {
    private static final Pattern CREATE_TASK_PATTERN = Pattern.compile("\\{?\\s*\"?action\"?\\s*:\\s*\"?CREATE_TASK\"?.*?\"?title\"?\\s*:\\s*\"([^\"]+)\"", Pattern.CASE_INSENSITIVE);
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AgentCommand parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return AgentCommand.unknown();
        }

        try {
            JsonNode root = objectMapper.readTree(raw.trim());
            String action = root.path("action").asText("UNKNOWN").toUpperCase(Locale.ROOT);
            String title = root.path("title").asText(null);
            return new AgentCommand(parseAction(action), title);
        } catch (Exception ignored) {
            Matcher matcher = CREATE_TASK_PATTERN.matcher(raw);
            if (matcher.find()) {
                return new AgentCommand(AgentAction.CREATE_TASK, matcher.group(1));
            }
            if (raw.toUpperCase(Locale.ROOT).contains("SHOW_TASKS")) {
                return new AgentCommand(AgentAction.SHOW_TASKS, null);
            }
            return AgentCommand.unknown();
        }
    }

    private AgentAction parseAction(String action) {
        try {
            return AgentAction.valueOf(action);
        } catch (Exception ignored) {
            return AgentAction.UNKNOWN;
        }
    }
}
