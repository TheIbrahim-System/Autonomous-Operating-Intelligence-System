package Future.Jarvis.config;

import Future.Jarvis.security.JarvisUserDetailsService;
import Future.Jarvis.security.JwtTokenProvider;
import Future.Jarvis.websocket.CognitiveEventWebSocketHandler;
import Future.Jarvis.websocket.WebSocketAuthInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * WebSocket Configuration for Real-Time Cognitive Event Streaming
 *
 * Enables WebSocket connections for:
 * - Live cognition traces
 * - Real-time agent activity
 * - Live orchestration events
 * - Memory retrievals
 * - World model updates
 * - Safety events
 * - Observability telemetry
 * - Cognitive Chat
 */
@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketConfigurer {

    private final CognitiveEventWebSocketHandler cognitiveEventWebSocketHandler;
    private final JwtTokenProvider jwtTokenProvider;
    private final JarvisUserDetailsService userDetailsService;

    @Bean
    public WebSocketAuthInterceptor webSocketAuthInterceptor() {
        return new WebSocketAuthInterceptor(jwtTokenProvider, userDetailsService);
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // Register the main cognitive event handler for various streams
        // Adjusted paths to match frontend's EventStreamProvider expectations
        registry.addHandler(cognitiveEventWebSocketHandler, "/ws/events/global")
                .setAllowedOrigins("*")
                .addInterceptors(webSocketAuthInterceptor());

        registry.addHandler(cognitiveEventWebSocketHandler, "/ws/events/cognition")
                .setAllowedOrigins("*")
                .addInterceptors(webSocketAuthInterceptor());

        registry.addHandler(cognitiveEventWebSocketHandler, "/ws/events/orchestration")
                .setAllowedOrigins("*")
                .addInterceptors(webSocketAuthInterceptor());

        registry.addHandler(cognitiveEventWebSocketHandler, "/ws/events/memory")
                .setAllowedOrigins("*")
                .addInterceptors(webSocketAuthInterceptor());

        registry.addHandler(cognitiveEventWebSocketHandler, "/ws/events/world-model")
                .setAllowedOrigins("*")
                .addInterceptors(webSocketAuthInterceptor());

        registry.addHandler(cognitiveEventWebSocketHandler, "/ws/events/observability")
                .setAllowedOrigins("*")
                .addInterceptors(webSocketAuthInterceptor());

        registry.addHandler(cognitiveEventWebSocketHandler, "/ws/events/safety")
                .setAllowedOrigins("*")
                .addInterceptors(webSocketAuthInterceptor());

        // Add handler for the cognitive chat, as expected by the frontend
        registry.addHandler(cognitiveEventWebSocketHandler, "/ws/chat") // Frontend uses /ws/chat directly
                .setAllowedOrigins("*")
                .addInterceptors(webSocketAuthInterceptor());
    }
}
