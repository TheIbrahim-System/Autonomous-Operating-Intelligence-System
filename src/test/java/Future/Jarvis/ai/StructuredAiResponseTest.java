package Future.Jarvis.ai;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StructuredAiResponseTest {

    @Test
    void parsesValidJsonResponse() {
        String json = "{\"action\":\"CREATE_TASK\",\"title\":\"buy milk\"}";
        StructuredAiResponse response = StructuredAiResponse.fromJson(json);

        assertEquals("CREATE_TASK", response.action());
        assertEquals("buy milk", response.title());
        assertTrue(response.isValid());
    }

    @Test
    void parsesShowTasksAction() {
        String json = "{\"action\":\"SHOW_TASKS\"}";
        StructuredAiResponse response = StructuredAiResponse.fromJson(json);

        assertEquals("SHOW_TASKS", response.action());
        assertTrue(response.isValid());
    }

    @Test
    void handlesEmptyResponse() {
        StructuredAiResponse response = StructuredAiResponse.fromJson("");

        assertEquals("UNKNOWN", response.action());
        // UNKNOWN is a valid action (has non-blank content)
        assertTrue(response.isValid());
    }

    @Test
    void handlesNullResponse() {
        StructuredAiResponse response = StructuredAiResponse.fromJson(null);

        assertEquals("UNKNOWN", response.action());
        // UNKNOWN is a valid action (has non-blank content)
        assertTrue(response.isValid());
    }

    @Test
    void parsesReasoningField() {
        String json = "{\"action\":\"UNKNOWN\",\"reasoning\":\"User input was unclear\"}";
        StructuredAiResponse response = StructuredAiResponse.fromJson(json);

        assertEquals("UNKNOWN", response.action());
        assertEquals("User input was unclear", response.reasoning());
    }

    @Test
    void createsValidUnknownResponse() {
        StructuredAiResponse response = StructuredAiResponse.unknown("Test reason");

        assertEquals("UNKNOWN", response.action());
        assertEquals("Test reason", response.reasoning());
        assertEquals(0.0, response.confidence());
    }
}


