package Future.Jarvis.dtos;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter; // Add Lombok Getter
import lombok.Setter; // Add Lombok Setter
import lombok.NoArgsConstructor; // Add Lombok NoArgsConstructor
import lombok.AllArgsConstructor; // Add Lombok AllArgsConstructor

/**
 * Refresh Token Request DTO
 *
 * Used when frontend needs to refresh an expiring JWT token.
 */
@Getter // Add Getter
@Setter // Add Setter
@NoArgsConstructor // Add NoArgsConstructor
@AllArgsConstructor // Add AllArgsConstructor
public class RefreshTokenRequest { // Change to class for Lombok annotations
        @NotBlank(message = "Refresh token is required")
        private String refreshToken; // Rename field to refreshToken
}
