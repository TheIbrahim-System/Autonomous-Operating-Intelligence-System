package Future.Jarvis.dtos;

import lombok.Builder;

import java.util.List;

@Builder
public record UserDTO(
        String id,
        String username,
        String email,
        List<String> roles
) {
}
