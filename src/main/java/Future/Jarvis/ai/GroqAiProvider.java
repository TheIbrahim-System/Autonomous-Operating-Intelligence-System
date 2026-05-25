package Future.Jarvis.ai;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.RestClientException;

import java.util.Map;

@Slf4j
@Component
public class GroqAiProvider extends AiProviderBase {
    private final RestTemplate restTemplate;
    private final AiProviderConfig config;

    public GroqAiProvider(RestTemplate restTemplate, AiProviderConfig config) {
        super("GROQ");
        this.restTemplate = restTemplate;
        this.config = config;
    }

    @Override
    public AiProviderType type() {
        return AiProviderType.GROQ;
    }

    @Override
    public boolean isEnabled() {
        return config.isGroqEnabled();
    }

    @Override
    protected void validateConfiguration() {
        if (config.getGroqApiKey() == null || config.getGroqApiKey().isBlank()) {
            throw new AiProviderException(AiProviderType.GROQ, "API key is not configured");
        }
        if (config.getGroqModel() == null || config.getGroqModel().isBlank()) {
            throw new AiProviderException(AiProviderType.GROQ, "Model is not configured");
        }
        if (config.getGroqBaseUrl() == null || config.getGroqBaseUrl().isBlank()) {
            throw new AiProviderException(AiProviderType.GROQ, "Base URL is not configured");
        }
    }

    @Override
    protected String callApi(String prompt) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(config.getGroqApiKey());

            var requestBody = Map.of(
                    "model", config.getGroqModel(),
                    "messages", new Object[]{
                            Map.of(
                                    "role", "user",
                                    "content", prompt
                            )
                    },
                    "temperature", 0.7,
                    "max_tokens", 1000
            );

            HttpEntity<Map> request = new HttpEntity<>(requestBody, headers);
            String url = config.getGroqBaseUrl() + "/chat/completions";

            log.debug("[GROQ] Calling endpoint: {}", url);

            Map<String, Object> response = restTemplate.postForObject(url, request, Map.class);

            if (response == null) {
                throw new AiProviderException(AiProviderType.GROQ, "Empty response received");
            }

            // Extract content from nested response structure
            Object choices = response.get("choices");
            if (choices instanceof java.util.List) {
                java.util.List<?> choicesList = (java.util.List<?>) choices;
                if (!choicesList.isEmpty()) {
                    Object firstChoice = choicesList.get(0);
                    if (firstChoice instanceof Map) {
                        Map<String, Object> choiceMap = (Map<String, Object>) firstChoice;
                        Object message = choiceMap.get("message");
                        if (message instanceof Map) {
                            Map<String, Object> messageMap = (Map<String, Object>) message;
                            Object content = messageMap.get("content");
                            if (content != null) {
                                String result = content.toString();
                                log.debug("[GROQ] Response length: {}", result.length());
                                return result;
                            }
                        }
                    }
                }
            }

            throw new AiProviderException(AiProviderType.GROQ, "Could not extract content from response");

        } catch (RestClientException ex) {
            log.error("[GROQ] Connection error: {}", ex.getMessage());
            throw new AiProviderException(AiProviderType.GROQ, "Failed to connect to Groq: " + ex.getMessage(), ex);
        }
    }
}
