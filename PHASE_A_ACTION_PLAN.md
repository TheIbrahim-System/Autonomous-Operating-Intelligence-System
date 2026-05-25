# PHASE A: IMMEDIATE STABILIZATION ACTION PLAN

**Date**: May 24, 2026
**Target**: Production-Ready Cognitive Infrastructure
**Timeline**: 6-8 weeks (with 40 hour/week effort)

---

## 🎯 WEEK 1-2: CODE QUALITY & WARNINGS ELIMINATION

### Action 1.1: Fix Lombok @Builder.Default Warnings (2 hours)

**Problem**: 7 compilation warnings about @Builder ignoring initializing expressions

**Files to Fix**:
1. `src/main/java/Future/Jarvis/research/ResearchOrchestrator.java` (5 fields)
2. `src/main/java/Future/Jarvis/research/benchmarking/CognitiveBenchmarkingSystem.java` (1 field)
3. `src/main/java/Future/Jarvis/research/experimentation/CognitiveExperimentationFramework.java` (1 field)

**Changes Required**:
```java
// BEFORE
@Builder
public class ResearchOrchestrator {
    private List<String> improvementHistory = new ArrayList<>();
    // ...
}

// AFTER
@Builder
public class ResearchOrchestrator {
    @Builder.Default
    private List<String> improvementHistory = new ArrayList<>();
    // ...
}
```

**Verification**:
```bash
cd D:\Jarvis
.\mvnw.cmd clean compile
# Verify: No Lombok @Builder warnings
```

### Action 1.2: Fix Unchecked Generics (1 hour)

**Problem**: MultiAgentCoordinator uses raw types

**File**: `src/main/java/Future/Jarvis/agents/orchestration/MultiAgentCoordinator.java`

**Changes Required**:
```java
// BEFORE
private Map agents = new ConcurrentHashMap();
private List<Future> pendingTasks = new CopyOnWriteArrayList();

// AFTER
private Map<String, AbstractAgent> agents = new ConcurrentHashMap<>();
private List<java.util.concurrent.Future<?>> pendingTasks = new CopyOnWriteArrayList<>();
```

**Alternative** (if breaking changes): Suppress warning
```java
@SuppressWarnings("unchecked")
public class MultiAgentCoordinator {
    // ...
}
```

**Verification**:
```bash
.\mvnw.cmd clean compiler:compile -Xlint:unchecked
# Verify: No unchecked operation warnings
```

### Action 1.3: Final Build Verification (1 hour)

```bash
# Full clean build
.\mvnw.cmd clean compile

# Run tests
.\mvnw.cmd test -DskipTests=false

# Build package
.\mvnw.cmd package -DskipTests

# Expected: BUILD SUCCESS with 0 warnings
```

---

## 🎯 WEEK 2-3: OBSERVABILITY INFRASTRUCTURE

### Action 2.1: Update Dependencies (1 hour)

**File**: `pom.xml`

Add before `</dependencies>`:
```xml
<!-- OpenTelemetry & Observability -->
<dependency>
    <groupId>io.opentelemetry.instrumentation</groupId>
    <artifactId>opentelemetry-spring-boot-starter</artifactId>
    <version>0.31.0</version>
</dependency>

<!-- Micrometer for Metrics -->
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-registry-prometheus</artifactId>
</dependency>

<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-tracing-bridge-otel</artifactId>
</dependency>

<!-- Actuator -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>

<!-- Structured Logging -->
<dependency>
    <groupId>net.logstash.logback</groupId>
    <artifactId>logstash-logback-encoder</artifactId>
    <version>7.4</version>
</dependency>
```

**Verification**:
```bash
.\mvnw.cmd dependency:resolve
# Verify: All dependencies resolve
```

### Action 2.2: Update Configuration (2 hours)

**File**: `src/main/resources/application.properties`

Add at end:
```properties
# ============================================================
# PHASE A: OBSERVABILITY CONFIGURATION
# ============================================================

# OpenTelemetry
otel.sdk.disabled=false
otel.metrics.exporter=prometheus
otel.traces.exporter=jaeger
otel.exporter.jaeger.endpoint=http://localhost:14250
otel.service.name=jarvis
otel.instrumentation.spring-web.enabled=true
otel.instrumentation.spring-webmvc.enabled=true
otel.instrumentation.logback-appender.enabled=true

# Actuator Endpoints
management.endpoints.web.exposure.include=health,metrics,prometheus
management.endpoint.health.show-details=always
management.endpoint.health.probes.enabled=true
management.health.livenessState.enabled=true
management.health.readinessState.enabled=true

# Metrics
management.metrics.enable.jvm=true
management.metrics.enable.process=true
management.metrics.enable.system=true
management.metrics.distribution.percentiles-histogram.http.server.requests=true

# Prometheus scrape endpoint
management.endpoints.web.base-path=/api/actuator
```

### Action 2.3: Create Structured Logging Config (1 hour)

**File**: New `src/main/resources/logback-spring.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<configuration>
    <springProperty name="APPLICATION_NAME" source="spring.application.name" defaultValue="jarvis"/>
    <property name="LOG_FILE" value="logs/jarvis.log"/>

    <!-- Console Appender -->
    <appender name="CONSOLE" class="ch.qos.logback.core.ConsoleAppender">
        <encoder>
            <pattern>%d{yyyy-MM-dd HH:mm:ss} [%X{traceId}] [%thread] %-5level %logger{36} - %msg%n</pattern>
        </encoder>
    </appender>

    <!-- File Appender with JSON Encoding -->
    <appender name="FILE" class="ch.qos.logback.core.rolling.RollingFileAppender">
        <file>${LOG_FILE}</file>
        <encoder class="net.logstash.logback.encoder.LogstashEncoder">
            <customFields>{"service":"${APPLICATION_NAME}","environment":"production"}</customFields>
        </encoder>
        <rollingPolicy class="ch.qos.logback.core.rolling.SizeAndTimeBasedRollingPolicy">
            <fileNamePattern>logs/jarvis-%d{yyyy-MM-dd}.%i.log</fileNamePattern>
            <maxFileSize>100MB</maxFileSize>
            <maxHistory>30</maxHistory>
        </rollingPolicy>
    </appender>

    <!-- Async File Appender -->
    <appender name="ASYNC_FILE" class="ch.qos.logback.classic.AsyncAppender">
        <queueSize>512</queueSize>
        <discardingThreshold>0</discardingThreshold>
        <appender-ref ref="FILE"/>
    </appender>

    <!-- Module-Specific Levels -->
    <logger name="Future.Jarvis" level="DEBUG"/>
    <logger name="Future.Jarvis.agents" level="DEBUG"/>
    <logger name="Future.Jarvis.cognition" level="DEBUG"/>
    <logger name="Future.Jarvis.ai" level="DEBUG"/>
    <logger name="Future.Jarvis.world" level="INFO"/>
    <logger name="Future.Jarvis.embodied" level="INFO"/>
    <logger name="org.springframework" level="INFO"/>
    <logger name="org.springframework.security" level="WARN"/>

    <!-- Root Logger -->
    <root level="INFO">
        <appender-ref ref="CONSOLE"/>
        <appender-ref ref="ASYNC_FILE"/>
    </root>
</configuration>
```

### Action 2.4: Create Observability Interceptor (2 hours)

**File**: New `src/main/java/Future/Jarvis/utils/ObservabilityInterceptor.java`

```java
package Future.Jarvis.utils;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class ObservabilityInterceptor implements HandlerInterceptor {

    private final MeterRegistry meterRegistry;
    private static final String TRACE_ID_HEADER = "X-Trace-ID";
    private static final String TRACE_ID_MDC = "traceId";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {

        // Get or generate trace ID
        String traceId = request.getHeader(TRACE_ID_HEADER);
        if (traceId == null) {
            traceId = UUID.randomUUID().toString();
        }

        MDC.put(TRACE_ID_MDC, traceId);
        request.setAttribute("startTime", System.currentTimeMillis());

        log.debug("HTTP Request [{}] {} {} from {}",
            traceId,
            request.getMethod(),
            request.getRequestURI(),
            request.getRemoteAddr());

        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) throws Exception {

        String traceId = MDC.get(TRACE_ID_MDC);
        Long startTime = (Long) request.getAttribute("startTime");

        if (startTime != null) {
            long duration = System.currentTimeMillis() - startTime;
            String endpoint = request.getRequestURI();
            String method = request.getMethod();
            int status = response.getStatus();

            // Record metrics
            Timer.builder("http.request.duration")
                .tag("method", method)
                .tag("endpoint", endpoint)
                .tag("status", String.valueOf(status))
                .register(meterRegistry)
                .record(duration, java.util.concurrent.TimeUnit.MILLISECONDS);

            log.info("HTTP Response [{}] {} {}: {} ms (status={})",
                traceId, method, endpoint, duration, status);
        }

        if (ex != null) {
            log.error("HTTP Exception [{}]: {}", traceId, ex.getMessage(), ex);
        }

        MDC.remove(TRACE_ID_MDC);
    }
}

@Component
class ObservabilityWebMvcConfigurer implements WebMvcConfigurer {

    private final ObservabilityInterceptor interceptor;

    public ObservabilityWebMvcConfigurer(ObservabilityInterceptor interceptor) {
        this.interceptor = interceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(interceptor);
    }
}
```

### Action 2.5: Create Health Check Service (1 hour)

**File**: New `src/main/java/Future/Jarvis/configs/JarvisHealthIndicator.java`

```java
package Future.Jarvis.configs;

import Future.Jarvis.repositories.CognitiveEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

@Slf4j
@Component("jarvisCore")
@RequiredArgsConstructor
public class JarvisHealthIndicator implements HealthIndicator {

    private final CognitiveEventRepository eventRepository;

    @Override
    public Health health() {
        try {
            // Check database connectivity
            eventRepository.count();

            // Check memory availability
            Runtime runtime = Runtime.getRuntime();
            long freeMemory = runtime.freeMemory();
            long maxMemory = runtime.maxMemory();
            double memoryUsage = (double) (maxMemory - freeMemory) / maxMemory;

            String status = memoryUsage > 0.9 ? "DEGRADED" : "UP";

            return Health.status(status)
                .withDetail("database", "OK")
                .withDetail("memory_usage", String.format("%.1f%%", memoryUsage * 100))
                .withDetail("free_memory_mb", freeMemory / (1024 * 1024))
                .build();
        } catch (Exception e) {
            log.error("Health check failed", e);
            return Health.down()
                .withDetail("error", e.getMessage())
                .build();
        }
    }
}
```

### Action 2.6: Create Metrics Service (2 hours)

**File**: New `src/main/java/Future/Jarvis/observability/JarvisMetricsService.java`

```java
package Future.Jarvis.observability;

import io.micrometer.core.instrument.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class JarvisMetricsService {

    private final MeterRegistry meterRegistry;

    // AI Provider Metrics
    public void recordAiProviderResponse(String provider, long latencyMs, boolean success) {
        Timer.builder("ai.provider.response")
            .tag("provider", provider)
            .tag("status", success ? "success" : "failure")
            .register(meterRegistry)
            .record(latencyMs, java.util.concurrent.TimeUnit.MILLISECONDS);
    }

    public void recordAiProviderFallback(String fromProvider, String toProvider) {
        Counter.builder("ai.provider.fallback")
            .tag("from", fromProvider)
            .tag("to", toProvider)
            .register(meterRegistry)
            .increment();
    }

    // Memory Metrics
    public void recordMemoryOperation(String operation, long latencyMs, boolean success) {
        Timer.builder("memory.operation")
            .tag("operation", operation)
            .tag("status", success ? "success" : "failure")
            .register(meterRegistry)
            .record(latencyMs, java.util.concurrent.TimeUnit.MILLISECONDS);
    }

    // Agent Metrics
    public void recordAgentAction(String agentType, String action, boolean success) {
        Counter.builder("agent.action.completed")
            .tag("agent_type", agentType)
            .tag("action", action)
            .tag("status", success ? "success" : "failure")
            .register(meterRegistry)
            .increment();
    }

    public void recordAgentActionDuration(String agentType, String action, long durationMs) {
        Timer.builder("agent.action.duration")
            .tag("agent_type", agentType)
            .tag("action", action)
            .register(meterRegistry)
            .record(durationMs, java.util.concurrent.TimeUnit.MILLISECONDS);
    }

    // Cognitive Event Metrics
    public void recordCognitiveEvent(String eventType) {
        Counter.builder("cognitive.event")
            .tag("type", eventType)
            .register(meterRegistry)
            .increment();
    }

    // World Model Metrics
    public void recordWorldModelUpdate(int entityCount, long latencyMs) {
        Gauge.builder("world.model.entities", () -> entityCount)
            .register(meterRegistry);

        Timer.builder("world.model.update")
            .register(meterRegistry)
            .record(latencyMs, java.util.concurrent.TimeUnit.MILLISECONDS);
    }
}
```

---

## 🎯 WEEK 3-4: EVENT BUS ENHANCEMENT

### Action 3.1: Enhance Event Bus with Persistence (2 hours)

**File**: Update `src/main/java/Future/Jarvis/cognition/CognitiveEventBus.java`

Add event replay capability:
```java
// Add method for event replay
public List<CognitiveEvent> replayEvents(Long userId, CognitiveEvent.EventType eventType) {
    return eventRepository.findByUserIdAndEventTypeOrderByCreatedAtDesc(userId, eventType);
}

// Add event retention policy
public void cleanupOldEvents(int retentionDays) {
    LocalDateTime cutoff = LocalDateTime.now().minusDays(retentionDays);
    eventRepository.deleteByCreatedAtBefore(cutoff);
    log.info("Cleaned up events before {}", cutoff);
}
```

### Action 3.2: Add Dead-Letter Queue Support (2 hours)

**File**: New `src/main/java/Future/Jarvis/cognition/DeadLetterEventHandler.java`

```java
package Future.Jarvis.cognition;

import Future.Jarvis.entities.CognitiveEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeadLetterEventHandler {

    // Handle events that failed processing
    public void handleFailedEvent(CognitiveEvent event, Exception error) {
        log.error("Dead letter event - Event: {} Error: {}", event.getId(), error.getMessage());
        // Store in dead letter queue table
        // Allow manual retry
    }
}
```

---

## 🎯 WEEK 4-5: RESILIENCE PATTERNS

### Action 4.1: Add Circuit Breaker (2 hours)

**File**: New `src/main/java/Future/Jarvis/ai/CircuitBreakerConfig.java`

```java
package Future.Jarvis.ai;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CircuitBreakerConfig {

    @Bean
    public CircuitBreaker aiProviderCircuitBreaker() {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
            .failureRateThreshold(50.0f)
            .waitDurationInOpenState(java.time.Duration.ofSeconds(30))
            .permittedNumberOfCallsInHalfOpenState(3)
            .slowCallRateThreshold(50.0f)
            .slowCallDurationThreshold(java.time.Duration.ofSeconds(10))
            .build();

        return CircuitBreakerRegistry.of(config).circuitBreaker("ai-provider");
    }
}
```

Add to `pom.xml`:
```xml
<dependency>
    <groupId>io.github.resilience4j</groupId>
    <artifactId>resilience4j-spring-boot3</artifactId>
    <version>2.1.0</version>
</dependency>
<dependency>
    <groupId>io.github.resilience4j</groupId>
    <artifactId>resilience4j-circuitbreaker</artifactId>
    <version>2.1.0</version>
</dependency>
```

---

## 🎯 WEEK 5-6: SECURITY HARDENING

### Action 5.1: Implement RBAC (3 hours)

**File**: New `src/main/java/Future/Jarvis/security/JarvisRole.java`

```java
package Future.Jarvis.security;

public enum JarvisRole {
    ADMIN("ROLE_ADMIN", "Administrator"),
    USER("ROLE_USER", "Regular User"),
    AGENT("ROLE_AGENT", "Agent"),
    VIEWER("ROLE_VIEWER", "Read-only Viewer");

    private final String authority;
    private final String description;

    JarvisRole(String authority, String description) {
        this.authority = authority;
        this.description = description;
    }

    public String getAuthority() {
        return authority;
    }
}
```

**File**: Update `src/main/java/Future/Jarvis/configs/SecurityConfig.java`

```java
@Bean
public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http
        .authorizeHttpRequests(auth -> auth
            .requestMatchers("/api/users/register", "/api/users/login").permitAll()
            .requestMatchers("/api/admin/**").hasRole("ADMIN")
            .requestMatchers("/api/agent/**").hasAnyRole("ADMIN", "USER", "AGENT")
            .requestMatchers("/api/actuator/**").hasRole("ADMIN")
            .anyRequest().authenticated()
        )
        .sessionManagement(session -> session
            .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
        )
        .cors(cors -> cors.configurationSource(corsConfigurationSource()));

    return http.build();
}
```

### Action 5.2: Add API Rate Limiting (2 hours)

**File**: New `src/main/java/Future/Jarvis/utils/RateLimitingInterceptor.java`

```java
package Future.Jarvis.utils;

import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RateLimiterConfig;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.time.Duration;

@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimitingInterceptor implements HandlerInterceptor {

    private final RateLimiter rateLimiter = createRateLimiter();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                            Object handler) throws Exception {

        if (!rateLimiter.acquirePermission()) {
            response.setStatus(429); // Too Many Requests
            response.getWriter().write("Rate limit exceeded");
            log.warn("Rate limit exceeded for {}", request.getRemoteAddr());
            return false;
        }
        return true;
    }

    private RateLimiter createRateLimiter() {
        RateLimiterConfig config = RateLimiterConfig.custom()
            .limitRefreshPeriod(Duration.ofSeconds(1))
            .limitForPeriod(100) // 100 requests per second
            .build();

        return RateLimiterRegistry.of(config).rateLimiter("api");
    }
}
```

---

## 🎯 WEEK 6-7: TESTING INFRASTRUCTURE

### Action 6.1: Create Integration Tests (4 hours)

**File**: New `src/test/java/Future/Jarvis/integration/SystemIntegrationTest.java`

```java
package Future.Jarvis.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SystemIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void testHealthCheck() throws Exception {
        mockMvc.perform(get("/api/actuator/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void testMetricsEndpoint() throws Exception {
        mockMvc.perform(get("/api/actuator/metrics"))
            .andExpect(status().isOk());
    }

    @Test
    void testFullUserJourney() throws Exception {
        // Test: Register → Login → Ask Agent → Verify Response
        // Full end-to-end test
    }
}
```

---

## 🎯 WEEK 7-8: FINAL VALIDATION

### Action 7.1: Cross-Stage Validation (2 hours)

**File**: New `src/test/java/Future/Jarvis/CrossStageValidationTest.java`

```java
package Future.Jarvis;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class CrossStageValidationTest {

    @Test
    void validateAllStagesOperational() {
        // Stage 1: Authentication ✅
        // Stage 2: AI Routing ✅
        // Stage 3: Memory ✅
        // Stage 4: Cognition ✅
        // ... etc
    }

    @Test
    void validateNoRegressions() {
        // Run all existing tests
        // Verify backwards compatibility
    }

    @Test
    void validateSafetyGovernance() {
        // Verify safety systems functional
    }
}
```

### Action 7.2: Performance Benchmarking (2 hours)

```bash
# Load test with Apache JMeter/Gatling
# Measure:
# - Response latency (p50, p95, p99)
# - Throughput (req/sec)
# - Error rates
# - Resource usage (CPU, memory, connections)
```

---

## 📊 STABILIZATION CHECKLIST

### Week 1-2: Code Quality
- [ ] Fix all Lombok warnings (7 issues)
- [ ] Fix unchecked generics (MultiAgentCoordinator)
- [ ] Verify zero compilation warnings
- [ ] All tests passing (41/41)
- [ ] Build successful

### Week 2-3: Observability
- [ ] Dependencies added
- [ ] Configuration updated
- [ ] Structured logging enabled
- [ ] Interceptor implemented
- [ ] Health checks working
- [ ] Metrics exposed (/metrics)

### Week 3-4: Event Bus
- [ ] Event replay capability
- [ ] Event cleanup policy
- [ ] Dead-letter queue support

### Week 4-5: Resilience
- [ ] Circuit breaker added
- [ ] Retry policies
- [ ] Timeout handling

### Week 5-6: Security
- [ ] RBAC implemented
- [ ] Rate limiting enabled
- [ ] Audit logging

### Week 6-7: Testing
- [ ] Integration tests
- [ ] Load tests
- [ ] Chaos tests
- [ ] Security tests

### Week 7-8: Validation
- [ ] All stages operational
- [ ] No regressions
- [ ] Performance acceptable
- [ ] Safety systems verified

---

## 🚀 PRODUCTION DEPLOYMENT CHECKLIST

- [ ] All compilation warnings fixed
- [ ] All tests passing (41/41 + new tests)
- [ ] Observability infrastructure running
- [ ] Health checks green
- [ ] Metrics being collected
- [ ] Logs being aggregated
- [ ] Distributed tracing enabled
- [ ] Alert rules configured
- [ ] Security hardening complete
- [ ] Performance benchmarks meet targets
- [ ] Documentation updated
- [ ] Rollback plan documented
- [ ] Monitoring dashboards setup
- [ ] On-call procedures defined

---

## 📞 SUPPORT & ROLLBACK

### If Issues Arise During Stabilization
1. Roll back last change
2. Investigate in isolated environment
3. Create new test for fix
4. Reapply with test coverage

### Emergency Rollback
```bash
git revert <commit-hash>
git commit -amend
.\mvnw.cmd clean package
# Deploy previous version
```

---

**Phase A Stabilization Action Plan Complete**
**Ready for Implementation**


