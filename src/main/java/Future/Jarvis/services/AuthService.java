package Future.Jarvis.services;

import Future.Jarvis.dtos.AuthResponseDTO;
import Future.Jarvis.dtos.LoginRequestDTO;
import Future.Jarvis.dtos.RegisterRequestDTO;
import Future.Jarvis.dtos.UserDTO;
import Future.Jarvis.entities.Users;
import Future.Jarvis.repositories.UserRepository;
import Future.Jarvis.security.JarvisUserPrincipal;
import Future.Jarvis.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;

    // Temporary store for refresh tokens. In production, this would be a persistent store (e.g., database)
    private final Map<String, String> refreshTokensStore = new ConcurrentHashMap<>(); // refreshToken -> userId

    @Transactional
    public AuthResponseDTO register(RegisterRequestDTO request) {
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new IllegalArgumentException("Email already in use.");
        }

        Users newUser = Users.builder()
                .name(request.getName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .roles("USER") // Default role
                .build();

        newUser = userRepository.save(newUser);

        // Authenticate the newly registered user
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);

        JarvisUserPrincipal userPrincipal = (JarvisUserPrincipal) authentication.getPrincipal();
        String accessToken = jwtTokenProvider.generateToken(userPrincipal.getEmail());
        String refreshToken = jwtTokenProvider.generateToken(userPrincipal.getEmail()); // Generate a proper refresh token
        refreshTokensStore.put(refreshToken, userPrincipal.getId()); // Store refresh token

        UserDTO userDTO = UserDTO.builder()
                .id(userPrincipal.getId())
                .username(newUser.getName()) // Use name as username
                .email(userPrincipal.getEmail())
                .roles(newUser.getRoleList()) // Use roles from the new user entity
                .build();

        return AuthResponseDTO.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .user(userDTO)
                .build();
    }

    public AuthResponseDTO login(LoginRequestDTO request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);

        JarvisUserPrincipal userPrincipal = (JarvisUserPrincipal) authentication.getPrincipal();
        String accessToken = jwtTokenProvider.generateToken(userPrincipal.getEmail());
        String refreshToken = jwtTokenProvider.generateToken(userPrincipal.getEmail()); // Generate a proper refresh token
        refreshTokensStore.put(refreshToken, userPrincipal.getId()); // Store refresh token

        // Fetch the full Users entity to get the name and roles
        Users loggedInUser = userRepository.findByEmail(userPrincipal.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("User not found after authentication."));

        UserDTO userDTO = UserDTO.builder()
                .id(userPrincipal.getId())
                .username(loggedInUser.getName()) // Use name as username
                .email(userPrincipal.getEmail())
                .roles(loggedInUser.getRoleList()) // Use roles from the logged-in user entity
                .build();

        return AuthResponseDTO.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .user(userDTO)
                .build();
    }

    public AuthResponseDTO refreshToken(String oldRefreshToken) {
        if (!jwtTokenProvider.isValid(oldRefreshToken) || !refreshTokensStore.containsKey(oldRefreshToken)) {
            throw new IllegalArgumentException("Invalid or expired refresh token.");
        }

        String email = jwtTokenProvider.extractSubject(oldRefreshToken);
        Users user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found for refresh token."));

        // Invalidate the old refresh token
        refreshTokensStore.remove(oldRefreshToken);

        String newAccessToken = jwtTokenProvider.generateToken(email);
        String newRefreshToken = jwtTokenProvider.generateToken(email); // Generate a new refresh token
        refreshTokensStore.put(newRefreshToken, String.valueOf(user.getId())); // Store new refresh token

        UserDTO userDTO = UserDTO.builder()
                .id(String.valueOf(user.getId()))
                .username(user.getName())
                .email(user.getEmail())
                .roles(user.getRoleList()) // Use roles from the user entity
                .build();

        return AuthResponseDTO.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .user(userDTO)
                .build();
    }

    public void logout(String refreshToken) {
        if (refreshTokensStore.containsKey(refreshToken)) {
            refreshTokensStore.remove(refreshToken);
        } else {
            throw new IllegalArgumentException("Refresh token not found or already invalidated.");
        }
    }
}
