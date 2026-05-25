package Future.Jarvis.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AgentRequestDto(
        @NotBlank(message = "Input is required")
        @Size(max = 3000, message = "Input must not exceed 3000 characters")
        String input
) {
}
