package Future.Jarvis.ai;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "jarvis.ai")
public record AiRoutingProperties(
        @NotBlank String activeProvider,
        @NotBlank String fallbackOrder,
        @NotBlank String defaultModel
) {
}
