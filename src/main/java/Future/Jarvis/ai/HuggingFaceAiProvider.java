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
public class HuggingFaceAiProvider extends AiProviderBase {
    private final RestTemplate restTemplate;
    private final AiProviderConfig config;

    public HuggingFaceAiProvider(RestTemplate restTemplate, AiProviderConfig config) {
        super("HUGGING_FACE");
        this.restTemplate = restTemplate;
        this.config = config;
    }

    @Override
    public AiProviderType type() {
        return AiProviderType.HUGGING_FACE;
    }

    @Override
    public boolean isEnabled() {
        return config.isHuggingFaceEnabled();
    }

    @Override
    protected void validateConfiguration() {
        if (config.getHuggingFaceApiKey() == null || config.getHuggingFaceApiKey().isBlank()) {
            throw new AiProviderException(AiProviderType.HUGGING_FACE, "API key is not configured");
        }
        if (config.getHuggingFaceModel() == null || config.getHuggingFaceModel().isBlank()) {
            throw new AiProviderException(AiProviderType.HUGGING_FACE, "Model is not configured");
        }
        if (config.getHuggingFaceBaseUrl() == null || config.getHuggingFaceBaseUrl().isBlank()) {
            throw new AiProviderException(AiProviderType.HUGGING_FACE, "Base URL is not configured");
        }
    }

    @Override
    protected String callApi(String prompt) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + config.getHuggingFaceApiKey());

            var requestBody = Map.of(
                    "inputs", prompt,
                    "parameters", Map.of(
                            "max_length", 1000,
                            "temperature", 0.7
                    )
            );

            HttpEntity<Map> request = new HttpEntity<>(requestBody, headers);
            String url = config.getHuggingFaceBaseUrl() + "/models/" + config.getHuggingFaceModel();

            log.debug("[HUGGING_FACE] Calling endpoint: {}", url);

            Object[] response = restTemplate.postForObject(url, request, Object[].class);

            if (response == null || response.length == 0) {
                throw new AiProviderException(AiProviderType.HUGGING_FACE, "Empty response received");
            }

            // Extract content from response array
            Object firstElement = response[0];
            if (firstElement instanceof Map) {
                Map<String, Object> resultMap = (Map<String, Object>) firstElement;
                Object generatedText = resultMap.get("generated_text");
                if (generatedText != null) {
                    String result = generatedText.toString();
                    log.debug("[HUGGING_FACE] Response length: {}", result.length());
                    return result;
                }
            }

            throw new AiProviderException(AiProviderType.HUGGING_FACE, "Could not extract content from response");

        } catch (RestClientException ex) {
            log.error("[HUGGING_FACE] Connection error: {}", ex.getMessage());
            throw new AiProviderException(AiProviderType.HUGGING_FACE, "Failed to connect to HuggingFace: " + ex.getMessage(), ex);
        }
    }
}
