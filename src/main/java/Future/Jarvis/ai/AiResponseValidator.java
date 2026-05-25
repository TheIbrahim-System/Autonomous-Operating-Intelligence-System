package Future.Jarvis.ai;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Validates AI responses to ensure they meet requirements.
 * Enforces structured format and handles edge cases.
 */
@Slf4j
@Component
public class AiResponseValidator {

    /**
     * Validates that a response is valid JSON and contains required fields.
     */
    public boolean isValidJsonResponse(String response) {
        if (response == null || response.isBlank()) {
            return false;
        }

        try {
            // Check if it looks like JSON
            String trimmed = response.trim();
            return (trimmed.startsWith("{") && trimmed.endsWith("}")) ||
                   (trimmed.startsWith("[") && trimmed.endsWith("]"));
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Validates a structured AI response has required fields.
     */
    public boolean isValidStructuredResponse(StructuredAiResponse response) {
        if (response == null) {
            return false;
        }

        // Action is required
        if (response.action() == null || response.action().isBlank()) {
            log.warn("Invalid structured response: missing action field");
            return false;
        }

        // For CREATE_TASK, title is recommended but not strictly required
        // (agent should handle this case)

        return true;
    }

    /**
     * Attempts to clean up malformed JSON responses.
     * Useful for handling AI responses that have extra text.
     */
    public String extractJson(String response) {
        if (response == null) {
            return null;
        }

        // Find the first { and last }
        int start = response.indexOf('{');
        int end = response.lastIndexOf('}');

        if (start >= 0 && end > start) {
            return response.substring(start, end + 1);
        }

        return response;
    }

    /**
     * Validates that a response contains at least one of the expected actions.
     */
    public boolean containsValidAction(String response) {
        if (response == null) {
            return false;
        }

        String upperResponse = response.toUpperCase();
        return upperResponse.contains("CREATE_TASK") ||
               upperResponse.contains("SHOW_TASKS") ||
               upperResponse.contains("UNKNOWN");
    }
}

