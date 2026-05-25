package Future.Jarvis.ai;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.Map;

@Slf4j
@Component
public class GeminiAiProvider extends AiProviderBase {
    private final RestTemplate restTemplate;
    private final AiProviderConfig config;

    public GeminiAiProvider(RestTemplate restTemplate, AiProviderConfig config) {
        super("GEMINI");
        this.restTemplate = restTemplate;
        this.config = config;
    }

    @Override
    public AiProviderType type() {
        return AiProviderType.GEMINI;
    }

    @Override
    public boolean isEnabled() {
        return config.isGeminiEnabled();
    }

    @Override
    protected void validateConfiguration() {
        if (config.getGeminiApiKey() == null || config.getGeminiApiKey().isBlank()) {
            throw new AiProviderException(AiProviderType.GEMINI, "API key is not configured");
        }
        if (config.getGeminiModel() == null || config.getGeminiModel().isBlank()) {
            throw new AiProviderException(AiProviderType.GEMINI, "Model is not configured");
        }
        if (config.getGeminiBaseUrl() == null || config.getGeminiBaseUrl().isBlank()) {
            throw new AiProviderException(AiProviderType.GEMINI, "Base URL is not configured");
        }
    }

    @Override
    protected String callApi(String prompt) {
        try {
            // Build URL with API key as query parameter
            URI uri = UriComponentsBuilder.fromUriString(config.getGeminiBaseUrl())
                    .path("/v1beta/models/{model}:generateContent")
                    .queryParam("key", config.getGeminiApiKey())
                    .buildAndExpand(config.getGeminiModel())
                    .toUri();

            log.debug("[GEMINI] Calling endpoint: {}", uri);

            // Build request body
            var requestBody = Map.of(
                    "contents", new Object[]{
                            Map.of(
                                    "parts", new Object[]{
                                            Map.of("text", prompt)
                                    }
                            )
                    }
            );

            Map<String, Object> response = restTemplate.postForObject(uri, requestBody, Map.class);

            if (response == null) {
                throw new AiProviderException(AiProviderType.GEMINI, "Empty response received");
            }

            // Extract content from nested response structure
            Object candidates = response.get("candidates");
            if (candidates instanceof java.util.List) {
                java.util.List<?> candidatesList = (java.util.List<?>) candidates;
                if (!candidatesList.isEmpty()) {
                    Object firstCandidate = candidatesList.get(0);
                    if (firstCandidate instanceof Map) {
                        Map<String, Object> candidateMap = (Map<String, Object>) firstCandidate;
                        Object content = candidateMap.get("content");
                        if (content instanceof Map) {
                            Map<String, Object> contentMap = (Map<String, Object>) content;
                            Object parts = contentMap.get("parts");
                            if (parts instanceof java.util.List) {
                                java.util.List<?> partsList = (java.util.List<?>) parts;
                                if (!partsList.isEmpty()) {
                                    Object firstPart = partsList.get(0);
                                    if (firstPart instanceof Map) {
                                        Map<String, Object> partMap = (Map<String, Object>) firstPart;
                                        Object text = partMap.get("text");
                                        if (text != null) {
                                            String result = text.toString();
                                            log.debug("[GEMINI] Response length: {}", result.length());
                                            return result;
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            throw new AiProviderException(AiProviderType.GEMINI, "Could not extract content from response");

        } catch (RestClientException ex) {
            log.error("[GEMINI] Connection error: {}", ex.getMessage());
            throw new AiProviderException(AiProviderType.GEMINI, "Failed to connect to Gemini: " + ex.getMessage(), ex);
        }
    }
}
