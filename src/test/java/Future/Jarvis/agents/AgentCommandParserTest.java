package Future.Jarvis.agents;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AgentCommandParserTest {
    private final AgentCommandParser parser = new AgentCommandParser();

    @Test
    void parseCreateTaskJson() {
        AgentCommand command = parser.parse("{\"action\":\"CREATE_TASK\",\"title\":\"Buy milk\"}");
        assertEquals(AgentAction.CREATE_TASK, command.action());
        assertEquals("Buy milk", command.title());
    }

    @Test
    void parseShowTasksJson() {
        AgentCommand command = parser.parse("{\"action\":\"SHOW_TASKS\"}");
        assertEquals(AgentAction.SHOW_TASKS, command.action());
    }
}
