package Future.Jarvis.ai;

import lombok.extern.slf4j.Slf4j;

/**
 * Base class for all AI providers.
 * Provides common functionality for request/response handling, error handling, and logging.
 */
@Slf4j
public abstract class AiProviderBase implements AiProvider {

    protected final String name;

    public AiProviderBase(String name) {
        this.name = name;
    }

    /**
     * Makes an HTTP request with error handling and logging.
     * Subclasses implement actual HTTP calls based on their specific APIs.
     */
    protected abstract String callApi(String prompt) throws AiProviderException;

    /**
     * Validates that required configuration is present.
     * Subclasses override to validate their specific required settings.
     */
    protected abstract void validateConfiguration();

    @Override
    public final String ask(String prompt) {
        if (prompt == null || prompt.isBlank()) {
            log.warn("[{}] Empty prompt received", name);
            throw new AiProviderException("Prompt cannot be empty");
        }

        try {
            validateConfiguration();
            log.debug("[{}] Calling API with prompt length: {}", name, prompt.length());
            String response = callApi(prompt);
            log.debug("[{}] Received response of length: {}", name, response.length());
            return response;
        } catch (AiProviderException ex) {
            log.error("[{}] Provider error: {}", name, ex.getMessage());
            throw ex;
        } catch (Exception ex) {
            log.error("[{}] Unexpected error during API call: {}", name, ex.getMessage(), ex);
            throw new AiProviderException("Failed to communicate with " + name + ": " + ex.getMessage(), ex);
        }
    }

    /**
     * Extracts text content from a JSON response.
     * Useful for parsing various API response formats.
     */
    protected String extractContent(String jsonContent) {
        try {
            // Simple JSON parsing without external dependencies
            if (jsonContent.contains("\"content\"")) {
                int start = jsonContent.indexOf("\"content\"") + 11;
                int end = jsonContent.indexOf("\"", start);
                return jsonContent.substring(start, end);
            }
            if (jsonContent.contains("\"text\"")) {
                int start = jsonContent.indexOf("\"text\"") + 8;
                int end = jsonContent.indexOf("\"", start);
                return jsonContent.substring(start, end);
            }
            if (jsonContent.contains("\"response\"")) {
                int start = jsonContent.indexOf("\"response\"") + 12;
                int end = jsonContent.indexOf("\"", start);
                return jsonContent.substring(start, end);
            }
            return jsonContent;
        } catch (Exception e) {
            log.warn("Failed to extract content from response, returning raw: {}", e.getMessage());
            return jsonContent;
        }
    }
}

