package Future.Jarvis.ai;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.RestClientException;

import java.util.Map;

@Slf4j
@Component
public class OllamaAiProvider extends AiProviderBase {
    private final RestTemplate restTemplate;
    private final AiProviderConfig config;

    public OllamaAiProvider(RestTemplate restTemplate, AiProviderConfig config) {
        super("OLLAMA");
        this.restTemplate = restTemplate;
        this.config = config;
    }

    @Override
    public AiProviderType type() {
        return AiProviderType.OLLAMA;
    }

    @Override
    public boolean isEnabled() {
        return config.isOllamaEnabled();
    }

    @Override
    protected void validateConfiguration() {
        if (config.getOllamaBaseUrl() == null || config.getOllamaBaseUrl().isBlank()) {
            throw new AiProviderException(AiProviderType.OLLAMA, "Base URL is not configured");
        }
        if (config.getOllamaModel() == null || config.getOllamaModel().isBlank()) {
            throw new AiProviderException(AiProviderType.OLLAMA, "Model is not configured");
        }
    }

    @Override
    protected String callApi(String prompt) {
        try {
            var request = Map.of(
                    "model", config.getOllamaModel(),
                    "prompt", prompt,
                    "stream", false
            );

            String url = config.getOllamaBaseUrl() + "/api/generate";
            log.debug("[OLLAMA] Calling endpoint: {}", url);

            var response = restTemplate.postForObject(url, request, Map.class);

            if (response == null || response.get("response") == null) {
                throw new AiProviderException(AiProviderType.OLLAMA, "Empty response received");
            }

            String content = response.get("response").toString();
            log.debug("[OLLAMA] Response length: {}", content.length());
            return content;

        } catch (RestClientException ex) {
            log.error("[OLLAMA] Connection error: {}", ex.getMessage());
            throw new AiProviderException(AiProviderType.OLLAMA, "Failed to connect to Ollama: " + ex.getMessage(), ex);
        }
    }
}
