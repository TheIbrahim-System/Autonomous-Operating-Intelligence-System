package Future.Jarvis.ai;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * DEPRECATED: Legacy component kept for compatibility.
 * All external API providers now implement their own HTTP logic.
 * This class is no longer used by any active AI providers.
 */
@Slf4j
@Component
@Deprecated(since = "2.0", forRemoval = true)
public class ExternalApiAiProvider {
    private final Map<AiProviderType, ProviderRuntime> providerRuntimeMap;

    public ExternalApiAiProvider() {
        this.providerRuntimeMap = Map.of(
                AiProviderType.HUGGING_FACE, new ProviderRuntime(false, "HUGGING_FACE uses direct HTTP implementation"),
                AiProviderType.GEMINI, new ProviderRuntime(false, "GEMINI uses direct HTTP implementation"),
                AiProviderType.GROQ, new ProviderRuntime(false, "GROQ uses direct HTTP implementation")
        );
        log.warn("ExternalApiAiProvider is deprecated. Use provider-specific implementations instead.");
    }

    public boolean isEnabled(AiProviderType type) {
        return providerRuntimeMap.get(type).enabled();
    }

    public String ask(AiProviderType type, String prompt) {
        if (!isEnabled(type)) {
            throw new IllegalStateException(type + " provider is not enabled");
        }
        throw new UnsupportedOperationException(type + " provider should use dedicated implementation");
    }

    private record ProviderRuntime(boolean enabled, String reason) {
    }
}
