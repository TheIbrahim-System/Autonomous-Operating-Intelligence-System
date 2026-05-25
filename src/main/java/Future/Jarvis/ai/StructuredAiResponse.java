package Future.Jarvis.ai;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Represents a structured response from AI providers.
 * Ensures all AI responses conform to this exact format.
 */
public record StructuredAiResponse(
        @JsonProperty("action")
        String action,

        @JsonProperty("title")
        String title,

        @JsonProperty("reasoning")
        String reasoning,

        @JsonProperty("confidence")
        Double confidence
) {
    /**
     * Creates a response with minimal required fields.
     */
    public StructuredAiResponse(String action, String title) {
        this(action, title, null, null);
    }

    /**
     * Creates a fallback unknown response.
     */
    public static StructuredAiResponse unknown(String reason) {
        return new StructuredAiResponse(
                "UNKNOWN",
                null,
                reason,
                0.0
        );
    }

    /**
     * Validates that the response has required fields.
     */
    public boolean isValid() {
        return action != null && !action.isBlank();
    }

    /**
     * Attempts to parse a JSON string into a structured response.
     */
    public static StructuredAiResponse fromJson(String json) {
        try {
            // Simple parsing without Jackson to avoid deserialization complexity
            if (json == null || json.isBlank()) {
                return unknown("Empty response");
            }

            // Extract action field
            String action = extractField(json, "action", "UNKNOWN");

            // Extract title field
            String title = extractField(json, "title", null);

            // Extract reasoning field
            String reasoning = extractField(json, "reasoning", null);

            // Extract confidence field
            Double confidence = null;
            String confStr = extractField(json, "confidence", null);
            if (confStr != null) {
                try {
                    confidence = Double.parseDouble(confStr);
                } catch (NumberFormatException e) {
                    // Ignore parsing errors
                }
            }

            return new StructuredAiResponse(action, title, reasoning, confidence);
        } catch (Exception e) {
            return unknown("Failed to parse response: " + e.getMessage());
        }
    }

    /**
     * Helper method to extract field values from JSON string.
     */
    private static String extractField(String json, String fieldName, String defaultValue) {
        try {
            String pattern = "\"" + fieldName + "\"\\s*:\\s*\"([^\"]*)\"";
            java.util.regex.Pattern p = java.util.regex.Pattern.compile(pattern);
            java.util.regex.Matcher m = p.matcher(json);
            if (m.find()) {
                return m.group(1);
            }
        } catch (Exception e) {
            // Ignore
        }
        return defaultValue;
    }

    @Override
    public String toString() {
        return String.format(
                "{\"action\":\"%s\"%s}",
                action,
                title != null ? ",\"title\":\"" + title + "\"" : ""
        );
    }
}

