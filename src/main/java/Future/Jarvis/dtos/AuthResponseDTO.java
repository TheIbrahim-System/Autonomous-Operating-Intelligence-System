package Future.Jarvis.dtos;

import lombok.Builder;

@Builder
public record AuthResponseDTO(
        String accessToken,
        String refreshToken,
        UserDTO user
) {}