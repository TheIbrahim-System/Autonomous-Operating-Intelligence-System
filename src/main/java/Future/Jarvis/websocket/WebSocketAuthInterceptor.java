package Future.Jarvis.websocket;

import Future.Jarvis.security.JarvisUserDetailsService;
import Future.Jarvis.security.JwtTokenProvider;
import Future.Jarvis.security.JarvisUserPrincipal; // Import JarvisUserPrincipal
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

public class WebSocketAuthInterceptor implements HandshakeInterceptor {

    private final JwtTokenProvider jwtTokenProvider;
    private final JarvisUserDetailsService userDetailsService;

    public WebSocketAuthInterceptor(JwtTokenProvider jwtTokenProvider, JarvisUserDetailsService userDetailsService) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.userDetailsService = userDetailsService;
    }

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, Map<String, Object> attributes) throws Exception {
        String token = null;

        // 1. Extract token from query parameters (frontend uses this)
        String query = request.getURI().getQuery();
        if (query != null && query.contains("token=")) {
            token = query.substring(query.indexOf("token=") + 6);
            if (token.contains("&")) {
                token = token.substring(0, token.indexOf("&"));
            }
        }

        // 2. Extract token from Authorization header (if not in query, or for other clients)
        if (token == null && request.getHeaders().containsKey("Authorization")) {
            String authHeader = request.getHeaders().getFirst("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                token = authHeader.substring(7);
            }
        }

        if (token != null && jwtTokenProvider.validateToken(token)) {
            String email = jwtTokenProvider.getUsername(token);
            UserDetails userDetails = userDetailsService.loadUserByUsername(email);

            // Store the authenticated user's ID in the WebSocket session attributes
            // This is crucial for CognitiveEventWebSocketHandler to retrieve the userId
            if (userDetails instanceof JarvisUserPrincipal) {
                attributes.put("userId", Long.valueOf(((JarvisUserPrincipal) userDetails).getId()));
                attributes.put("jwt", token); // Also store the token for potential re-validation or logging
                return true; // Allow handshake
            }
        }

        response.setStatusCode(org.springframework.http.HttpStatus.UNAUTHORIZED);
        return false; // Deny handshake
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, Exception exception) {
        // Nothing to do after handshake
    }
}
