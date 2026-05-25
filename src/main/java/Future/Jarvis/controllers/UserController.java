package Future.Jarvis.controllers;

import Future.Jarvis.dtos.LoginDto;
import Future.Jarvis.dtos.AuthResponseDto;
import Future.Jarvis.dtos.RegisterDto;
import Future.Jarvis.dtos.RefreshTokenRequest;
import Future.Jarvis.security.JwtTokenProvider;
import Future.Jarvis.services.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final JwtTokenProvider jwtTokenProvider;

    @PostMapping("/register")
    public ResponseEntity<RegisterDto> registerUser(@Valid @RequestBody RegisterDto registerDto) {
        var createdUser = userService.createUser(registerDto);
        return ResponseEntity.ok(createdUser);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponseDto> loginUser(@Valid @RequestBody LoginDto loginDto) {
        var response = userService.loginUser(loginDto);
        return ResponseEntity.ok(response);
    }

    /**
     * Refresh JWT token when nearing expiration
     *
     * Frontend should call this before token expires to renew access.
     * Token must still be valid (not yet expired).
     */
    @PostMapping("/refresh-token")
    public ResponseEntity<AuthResponseDto> refreshToken(@Valid @RequestBody RefreshTokenRequest request) {
        String token = request.token();

        // Validate token is still valid
        if (!jwtTokenProvider.isValid(token)) {
            log.warn("Token refresh failed: token is invalid or expired");
            throw new IllegalArgumentException("Token is invalid or expired");
        }

        // Extract user email from token
        String userEmail = jwtTokenProvider.extractSubject(token);

        // Generate new token
        String newToken = jwtTokenProvider.generateToken(userEmail);
        long expirationTime = jwtTokenProvider.expirationEpochMillis();

        log.info("Token refreshed for user: {}", userEmail);

        return ResponseEntity.ok(new AuthResponseDto(
                newToken,
                "Bearer",
                expirationTime,
                userEmail
        ));
    }

}
