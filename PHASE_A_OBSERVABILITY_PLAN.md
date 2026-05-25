# PHASE A: OBSERVABILITY IMPLEMENTATION STRATEGY

**Date**: May 24, 2026
**Target**: Production-Grade Telemetry & Monitoring

---

## 🎯 OBSERVABILITY VISION

Transform JARVIS from a system with basic logging to **enterprise-grade observable infrastructure** with:

- **Distributed Tracing**: Complete request flow visibility
- **Metrics & Monitoring**: Real-time performance insights
- **Structured Logging**: Correlated, searchable logs
- **Health Checks**: System state visibility
- **Dashboards**: Key performance indicators
- **Alerting**: Proactive issue detection

---

## 📊 CURRENT STATE vs TARGET STATE

### Current State
```
✅ SLF4J/Logback logging configured
✅ Per-module logging levels
✅ Basic observability services exist
❌ No distributed tracing
❌ No metrics collection
❌ No correlation IDs
❌ No health endpoints
❌ No dashboards
❌ No alerting
```

### Target State (Phase A Complete)
```
✅ SLF4J/Logback logging (enhanced)
✅ OpenTelemetry distributed tracing
✅ Prometheus metrics collection
✅ Structured logging with correlation
✅ Health check endpoints
✅ Grafana dashboards
✅ Alerting rules
✅ Log aggregation support
```

---

## 🏗️ OBSERVABILITY ARCHITECTURE

```
┌─────────────────────────────────────────────────────────────────┐
│                    Applications (JARVIS)                         │
│  ├─ Controllers                                                  │
│  ├─ Services                                                     │
│  └─ Agents                                                       │
└────────────────────────┬────────────────────────────────────────┘
                         │
        ┌────────────────┼─────────────────┐
        │                │                 │
        ▼                ▼                 ▼
    ┌────────┐     ┌──────────┐    ┌──────────┐
    │Logs    │     │Traces    │    │Metrics   │
    │(Logback)│     │(OTel)    │    │(Micrometer)│
    └────┬───┘     └────┬─────┘    └────┬─────┘
         │              │               │
         │              │               │
    ┌────▼──────────────▼───────────────▼────┐
    │    Observability Collectors             │
    │  ├─ Log Forwarder → Loki/ELK            │
    │  ├─ Trace Exporter → Jaeger/Zipkin      │
    │  └─ Metrics Exporter → Prometheus       │
    └────┬──────────────────────────────────┘
         │
    ┌────▼─────────────────────────────────┐
    │    Visualization Layer                │
    │  ├─ Grafana Dashboards                │
    │  ├─ Jaeger UI                         │
    │  └─ Prometheus Alerts                 │
    └──────────────────────────────────────┘
```

---

## 🔧 PHASE A OBSERVABILITY IMPLEMENTATION

### Step 1: Dependency Management (2 hours)

Add to `pom.xml`:
```xml
<!-- OpenTelemetry -->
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

<!-- Actuator for health/metrics -->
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

<!-- Micrometer Tracing -->
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-tracing-bridge-otel</artifactId>
</dependency>
```

### Step 2: Application Configuration (3 hours)

**File**: `application.properties`
```properties
# OpenTelemetry Configuration
otel.sdk.disabled=false
otel.metrics.exporter=prometheus
otel.traces.exporter=jaeger
otel.exporter.jaeger.endpoint=http://localhost:14250
otel.service.name=jarvis

# Micrometer Configuration
management.endpoints.web.exposure.include=health,metrics,prometheus
management.endpoint.health.show-details=always
management.metrics.enable.jvm=true
management.metrics.enable.process=true
management.metrics.enable.system=true

# Actuator
server.servlet.context-path=/jarvis
management.endpoints.web.base-path=/api/actuator

# Logging
logging.level.root=INFO
logging.level.Future.Jarvis=DEBUG
logging.pattern.console=%d{yyyy-MM-dd HH:mm:ss} [%X{traceId}] %-5p %c{1} - %m%n
```

**File**: New `logback-spring.xml`
```xml
<?xml version="1.0" encoding="UTF-8"?>
<configuration>
    <springProperty name="APPLICATION_NAME" source="spring.application.name" defaultValue="jarvis"/>

    <!-- Console Appender (Structured) -->
    <appender name="CONSOLE" class="ch.qos.logback.core.ConsoleAppender">
        <encoder class="net.logstash.logback.encoder.LogstashEncoder">
            <customFields>{"service":"${APPLICATION_NAME}"}</customFields>
        </encoder>
    </appender>

    <!-- File Appender (Async) -->
    <appender name="FILE" class="ch.qos.logback.core.rolling.RollingFileAppender">
        <file>logs/jarvis.log</file>
        <encoder class="net.logstash.logback.encoder.LogstashEncoder"/>
        <rollingPolicy class="ch.qos.logback.core.rolling.SizeAndTimeBasedRollingPolicy">
            <fileNamePattern>logs/jarvis-%d{yyyy-MM-dd}.%i.log</fileNamePattern>
            <maxFileSize>100MB</maxFileSize>
            <maxHistory>30</maxHistory>
        </rollingPolicy>
    </appender>

    <!-- Async Appender -->
    <appender name="ASYNC_FILE" class="ch.qos.logback.classic.AsyncAppender">
        <queueSize>512</queueSize>
        <discardingThreshold>0</discardingThreshold>
        <appender-ref ref="FILE"/>
    </appender>

    <!-- Module-specific levels -->
    <logger name="Future.Jarvis" level="DEBUG"/>
    <logger name="Future.Jarvis.agents" level="DEBUG"/>
    <logger name="Future.Jarvis.cognition" level="DEBUG"/>
    <logger name="Future.Jarvis.ai" level="DEBUG"/>
    <logger name="Future.Jarvis.memory" level="INFO"/>
    <logger name="org.springframework" level="INFO"/>

    <!-- Root Logger -->
    <root level="INFO">
        <appender-ref ref="CONSOLE"/>
        <appender-ref ref="ASYNC_FILE"/>
    </root>
</configuration>
```

### Step 3: Observability Interceptor (4 hours)

**File**: New `utils/ObservabilityInterceptor.java`
```java
package Future.Jarvis.utils;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;

import java.util.UUID;

/**
 * Observability interceptor for:
 * - Request/response timing
 * - Correlation ID propagation
 * - Distributed tracing
 * - Metrics collection
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ObservabilityInterceptor implements HandlerInterceptor {

    private final MeterRegistry meterRegistry;
    private static final String TRACE_ID = "traceId";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // Generate/propagate correlation ID
        String traceId = request.getHeader(TRACE_ID);
        if (traceId == null) {
            traceId = UUID.randomUUID().toString();
        }
        MDC.put(TRACE_ID, traceId);

        // Store request start time
        request.setAttribute("startTime", System.currentTimeMillis());

        log.info("Request started: {} {} [traceId={}]",
            request.getMethod(), request.getRequestURI(), traceId);

        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                               Object handler, Exception ex) throws Exception {
        String traceId = MDC.get(TRACE_ID);
        Long startTime = (Long) request.getAttribute("startTime");

        if (startTime != null) {
            long duration = System.currentTimeMillis() - startTime;
            String endpoint = request.getRequestURI();
            String method = request.getMethod();

            // Record metrics
            Timer.builder("http.request")
                .tag("endpoint", endpoint)
                .tag("method", method)
                .tag("status", String.valueOf(response.getStatus()))
                .register(meterRegistry)
                .record(duration, java.util.concurrent.TimeUnit.MILLISECONDS);

            log.info("Request completed: {} {} - {} ms [status={}] [traceId={}]",
                method, endpoint, duration, response.getStatus(), traceId);
        }

        MDC.remove(TRACE_ID);
    }
}
```

### Step 4: Health Check Endpoints (2 hours)

**File**: New `config/HealthCheckConfig.java`
```java
package Future.Jarvis.configs;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

@Component("jarvisHealth")
public class JarvisHealthIndicator implements HealthIndicator {

    @Override
    public Health health() {
        try {
            // Check core systems
            boolean aiSystemHealthy = checkAiSystem();
            boolean memorySystemHealthy = checkMemorySystem();
            boolean agentSystemHealthy = checkAgentSystem();

            if (aiSystemHealthy && memorySystemHealthy && agentSystemHealthy) {
                return Health.up()
                    .withDetail("ai_system", "OK")
                    .withDetail("memory_system", "OK")
                    .withDetail("agent_system", "OK")
                    .build();
            } else {
                return Health.degraded()
                    .withDetail("ai_system", aiSystemHealthy ? "OK" : "DEGRADED")
                    .withDetail("memory_system", memorySystemHealthy ? "OK" : "DEGRADED")
                    .withDetail("agent_system", agentSystemHealthy ? "OK" : "DEGRADED")
                    .build();
            }
        } catch (Exception e) {
            return Health.down()
                .withDetail("error", e.getMessage())
                .build();
        }
    }

    private boolean checkAiSystem() {
        // Implementation: check AI provider routing
        return true;
    }

    private boolean checkMemorySystem() {
        // Implementation: check memory service
        return true;
    }

    private boolean checkAgentSystem() {
        // Implementation: check agent coordinator
        return true;
    }
}
```

### Step 5: Custom Metrics (3 hours)

**File**: New `observability/JarvisMetricsService.java`
```java
package Future.Jarvis.observability;

import io.micrometer.core.instrument.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Custom metrics for JARVIS cognitive system
 */
@Service
@RequiredArgsConstructor
public class JarvisMetricsService {

    private final MeterRegistry meterRegistry;

    public void recordAiResponse(String provider, long latencyMs, boolean success) {
        Timer.builder("ai.response")
            .tag("provider", provider)
            .tag("status", success ? "success" : "failure")
            .register(meterRegistry)
            .record(latencyMs, java.util.concurrent.TimeUnit.MILLISECONDS);
    }

    public void recordMemoryOperation(String operation, long latencyMs) {
        Timer.builder("memory.operation")
            .tag("type", operation)
            .register(meterRegistry)
            .record(latencyMs, java.util.concurrent.TimeUnit.MILLISECONDS);
    }

    public void recordAgentAction(String agentType, String action, boolean success) {
        Counter.builder("agent.action")
            .tag("type", agentType)
            .tag("action", action)
            .tag("status", success ? "success" : "failure")
            .register(meterRegistry)
            .increment();
    }

    public void recordCognitiveEvent(String eventType) {
        Counter.builder("cognitive.event")
            .tag("type", eventType)
            .register(meterRegistry)
            .increment();
    }

    public void recordWorldModelUpdate(long items, long latencyMs) {
        Gauge.builder("world.model.items", () -> items)
            .register(meterRegistry);

        Timer.builder("world.model.update")
            .register(meterRegistry)
            .record(latencyMs, java.util.concurrent.TimeUnit.MILLISECONDS);
    }
}
```

### Step 6: Distributed Tracing Integration (4 hours)

**File**: New `observability/DistributedTracingService.java`
```java
package Future.Jarvis.observability;

import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.context.Context;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Distributed tracing service for cross-service visibility
 */
@Service
@RequiredArgsConstructor
public class DistributedTracingService {

    private final Tracer tracer;

    public <T> T traceSpan(String spanName, java.util.function.Supplier<T> operation) {
        Span span = tracer.spanBuilder(spanName).startSpan();
        try (var ignored = span.makeCurrent()) {
            return operation.get();
        } finally {
            span.end();
        }
    }

    public void traceSpanAsync(String spanName, Runnable operation) {
        Span span = tracer.spanBuilder(spanName).startSpan();
        try (var ignored = span.makeCurrent()) {
            operation.run();
        } finally {
            span.end();
        }
    }

    public void addEventToSpan(String eventName, String details) {
        Span currentSpan = Span.current();
        if (currentSpan != null && currentSpan.isRecording()) {
            currentSpan.addEvent(eventName);
        }
    }
}
```

### Step 7: Grafana Dashboard Configuration (5 hours)

**File**: New `config/grafana-dashboard.json` (Dashboard JSON)
```json
{
  "dashboard": {
    "title": "JARVIS System Observability",
    "panels": [
      {
        "title": "Request Latency (p95)",
        "targets": [
          {
            "expr": "histogram_quantile(0.95, http_request_duration_seconds)"
          }
        ]
      },
      {
        "title": "AI Provider Success Rate",
        "targets": [
          {
            "expr": "rate(ai_response_success_total[5m])"
          }
        ]
      },
      {
        "title": "Active Agents",
        "targets": [
          {
            "expr": "agent_active_count"
          }
        ]
      },
      {
        "title": "Memory System Performance",
        "targets": [
          {
            "expr": "histogram_quantile(0.95, memory_operation_duration_seconds)"
          }
        ]
      },
      {
        "title": "Cognitive Events/sec",
        "targets": [
          {
            "expr": "rate(cognitive_event_total[5m])"
          }
        ]
      }
    ]
  }
}
```

---

## 📊 OBSERVABILITY METRICS CATALOG

### Core Metrics

**Request Metrics**:
- `http.request.duration` - Total request processing time
- `http.request.count` - Number of requests by endpoint
- `http.request.errors` - Error rate by endpoint

**AI Provider Metrics**:
- `ai.response.latency` - Response time by provider
- `ai.response.success` - Success rate by provider
- `ai.provider.fallback` - Fallback activation count

**Memory Metrics**:
- `memory.operation.latency` - Operation duration
- `memory.items` - Item count in memory
- `memory.hit.ratio` - Cache hit ratio

**Agent Metrics**:
- `agent.active.count` - Active agents
- `agent.action.duration` - Action execution time
- `agent.action.failure` - Failure count by type

**Cognitive Metrics**:
- `cognitive.event.count` - Events per type
- `cognitive.loop.duration` - Full cycle time
- `cognitive.plan.complexity` - Plan decomposition depth

**System Metrics**:
- `jvm.memory.used` - JVM heap usage
- `jvm.threads.live` - Active thread count
- `process.cpu.usage` - CPU utilization

---

## 🚨 ALERTING RULES

**File**: New `config/alerting-rules.yaml`
```yaml
groups:
  - name: jarvis_alerts
    rules:
      - alert: HighErrorRate
        expr: rate(http_request_errors_total[5m]) > 0.05
        annotations:
          summary: "High error rate detected"

      - alert: AiProviderDown
        expr: rate(ai_response_success_total[5m]) == 0
        annotations:
          summary: "AI provider is unavailable"

      - alert: HighMemoryUsage
        expr: jvm_memory_used_bytes / jvm_memory_max_bytes > 0.9
        annotations:
          summary: "JVM memory usage critical"

      - alert: HighLatency
        expr: histogram_quantile(0.95, http_request_duration_seconds) > 5
        annotations:
          summary: "Request latency is high"

      - alert: HealthCheckFailing
        expr: health_check_status == 0
        annotations:
          summary: "Health check is failing"
```

---

## 🔄 LOG CORRELATION STRATEGY

### Correlation ID Flow
```
HTTP Request
    ↓
[ObservabilityInterceptor] generates/extracts traceId
    ↓
MDC.put(traceId) → Available to all loggers
    ↓
Service Layer
    ↓
Propagate in headers for external calls
    ↓
Response
    ↓
MDC.remove() cleanup
```

### Log Search Example
```
# Find all logs for specific request
curl 'http://localhost:3100/loki/api/v1/query?query={traceId="abc123"}'

# Find all errors in specific service
curl 'http://localhost:3100/loki/api/v1/query?query={service="jarvis", level="ERROR"}'

# Performance analysis
curl 'http://localhost:3100/loki/api/v1/query?query={service="jarvis", operation="ai_response"}'
```

---

## 🧪 TESTING OBSERVABILITY

**File**: New `ObservabilityIntegrationTest.java`
```java
@SpringBootTest
class ObservabilityIntegrationTest {

    @Test
    void testMetricsExposure() {
        // Verify /actuator/metrics endpoint
        // Verify metric counts increment correctly
    }

    @Test
    void testDistributedTracing() {
        // Make request
        // Verify trace appears in Jaeger
        // Verify connections between services
    }

    @Test
    void testHealthChecks() {
        // Call /actuator/health
        // Verify all components report correctly
        // Verify degradation vs down status
    }

    @Test
    void testStructuredLogging() {
        // Verify logs contain JSON structure
        // Verify correlation IDs present
        // Verify field consistency
    }
}
```

---

## 🚀 DEPLOYMENT REQUIREMENTS

### Infrastructure Stack
```
Service:              JARVIS (Spring Boot)
Metrics Collector:    Prometheus
Trace Collector:      Jaeger
Log Aggregation:      Loki or ELK
Visualization:        Grafana
Alerting:             Prometheus AlertManager
```

### Docker Compose (for local development)
```yaml
version: '3.8'
services:
  jaeger:
    image: jaegertracing/all-in-one
    ports:
      - "14250:14250"
      - "16686:16686"

  prometheus:
    image: prom/prometheus
    volumes:
      - ./prometheus.yml:/etc/prometheus/prometheus.yml
    ports:
      - "9090:9090"

  grafana:
    image: grafana/grafana
    ports:
      - "3000:3000"
    environment:
      GF_SECURITY_ADMIN_PASSWORD: admin

  loki:
    image: grafana/loki
    ports:
      - "3100:3100"
```

---

## ✅ COMPLETION CHECKLIST

- [ ] Dependencies added to pom.xml
- [ ] OpenTelemetry configured
- [ ] Structured logging enabled
- [ ] ObservabilityInterceptor implemented
- [ ] Custom metrics service created
- [ ] Distributed tracing integrated
- [ ] Health check endpoints implemented
- [ ] Grafana dashboards configured
- [ ] Alerting rules created
- [ ] Tests updated for observability
- [ ] Documentation updated
- [ ] Monitoring verified end-to-end

---

**Observability Strategy Complete**
**Ready for Implementation**


