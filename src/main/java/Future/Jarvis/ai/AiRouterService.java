package Future.Jarvis.ai;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Smart AI Router that:
 * - Routes requests to the best available AI provider
 * - Implements fallback strategies when providers fail
 * - Handles retries and graceful degradation
 * - Enforces structured response format
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiRouterService {
    private final List<AiProvider> providers;
    private final AiRoutingProperties aiRoutingProperties;
    private static final int MAX_RETRIES = 2;

    /**
     * Main entry point for asking AI providers.
     * Implements intelligent routing with fallback and retry mechanisms.
     */
    public String ask(String prompt) {
        if (prompt == null || prompt.isBlank()) {
            throw new IllegalArgumentException("Prompt cannot be empty");
        }

        Map<AiProviderType, AiProvider> providersByType = buildProviderMap();
        List<AiProviderType> fallbackOrder = parseFallbackOrder();

        log.info("AI Router: Processing prompt with {} providers available", fallbackOrder.size());

        // Try each provider in fallback order
        for (int attempt = 0; attempt < MAX_RETRIES; attempt++) {
            for (AiProviderType type : fallbackOrder) {
                AiProvider provider = providersByType.get(type);
                if (provider == null || !provider.isEnabled()) {
                    log.debug("Provider {} is not available", type);
                    continue;
                }

                try {
                    log.info("Attempt {}/{}: Trying provider {}", attempt + 1, MAX_RETRIES, type);
                    String response = provider.ask(prompt);
                    log.info("Successfully received response from provider: {}", type);
                    return response;
                } catch (AiProviderException ex) {
                    log.warn("Provider {} failed (attempt {}): {}", type, attempt + 1, ex.getMessage());
                } catch (Exception ex) {
                    log.error("Unexpected error from provider {} (attempt {}): {}", type, attempt + 1, ex.getMessage(), ex);
                }
            }
        }

        // If all providers fail, throw error with details
        String availableProviders = fallbackOrder.stream()
                .filter(type -> {
                    AiProvider provider = providersByType.get(type);
                    return provider != null && provider.isEnabled();
                })
                .map(Object::toString)
                .collect(Collectors.joining(", "));

        String errorMsg = "No available AI provider could process the request. Tried: " +
                          (availableProviders.isEmpty() ? "NONE" : availableProviders);
        log.error(errorMsg);
        throw new IllegalStateException(errorMsg);
    }

    /**
     * Builds a map of providers by type for quick lookup.
     */
    private Map<AiProviderType, AiProvider> buildProviderMap() {
        return providers.stream()
                .collect(Collectors.toMap(AiProvider::type, provider -> provider));
    }

    /**
     * Parses the fallback order from configuration.
     */
    private List<AiProviderType> parseFallbackOrder() {
        return Arrays.stream(aiRoutingProperties.fallbackOrder().split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .map(s -> {
                    try {
                        return AiProviderType.valueOf(s.toUpperCase());
                    } catch (IllegalArgumentException e) {
                        log.warn("Unknown provider type in fallback order: {}", s);
                        return null;
                    }
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * Gets all enabled providers and their status.
     */
    public Map<String, Object> getProviderStatus() {
        Map<String, Object> status = new LinkedHashMap<>();
        for (AiProvider provider : providers) {
            status.put(
                    provider.type().toString(),
                    Map.of(
                            "enabled", provider.isEnabled(),
                            "type", provider.getClass().getSimpleName()
                    )
            );
        }
        return status;
    }
}
