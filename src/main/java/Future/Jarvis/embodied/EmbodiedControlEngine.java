package Future.Jarvis.embodied;

import Future.Jarvis.embodied.adapters.HardwareAdapterRegistry;
import Future.Jarvis.embodied.model.*;
import Future.Jarvis.world.WorldModelEngine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmbodiedControlEngine {

    private final WorldModelEngine worldModelEngine;
    private final SensorFusionEngine sensorFusionEngine;
    private final SpatialWorldModelingSystem spatialWorldModelingSystem;
    private final MotorPlanningSystem motorPlanningSystem;
    private final PhysicalSimulationValidationEngine simulationEngine;
    private final PhysicalSafetyGovernanceService safetyGovernanceService;
    private final RealTimeControlSystem realTimeControlSystem;
    private final EmbodiedAgentCoordinationService coordinationService;
    private final EmbodiedMemorySystem embodiedMemorySystem;
    private final EmbodiedObservabilityService observabilityService;
    private final HardwareAdapterRegistry adapterRegistry;

    @Value("${jarvis.embodied.enabled:true}")
    private boolean embodiedEnabled;

    @Value("${jarvis.embodied.sandbox-mode:true}")
    private boolean sandboxMode;

    @Value("${jarvis.embodied.max-steps:12}")
    private int maxAllowedSteps;

    private final Map<Long, ReentrantLock> executionLocks = new ConcurrentHashMap<>();
    private final Map<Long, AtomicInteger> activeExecutions = new ConcurrentHashMap<>();
    private static final int MAX_EXECUTION_DEPTH = 1;

    @Scheduled(fixedDelayString = "${jarvis.embodied.cycle.interval-ms:70000}", initialDelay = 40000)
    public void scheduledEmbodiedAwarenessCycle() {
        if (!embodiedEnabled) {
            return;
        }
        // Probe known users from memory layer to maintain continuous embodied awareness without physical actions.
        Set<Long> users = collectKnownUsersFromEmbodiedMemory();
        for (Long userId : users) {
            try {
                refreshEmbodiedAwareness(userId, "scheduled");
            } catch (Exception ex) {
                log.error("Embodied awareness cycle failed for user {}: {}", userId, ex.getMessage(), ex);
            }
        }
    }

    public EmbodiedExecutionReport execute(EmbodiedCommand command) {
        if (!embodiedEnabled) {
            return fallbackReport(command, "Embodied engine disabled");
        }

        if (command.userId() == null) {
            throw new IllegalArgumentException("User id is required");
        }
        if (command.objective() == null || command.objective().isBlank()) {
            throw new IllegalArgumentException("Objective is required");
        }

        AtomicInteger depth = activeExecutions.computeIfAbsent(command.userId(), ignored -> new AtomicInteger(0));
        if (depth.incrementAndGet() > MAX_EXECUTION_DEPTH) {
            depth.decrementAndGet();
            return fallbackReport(command, "Execution rejected by recursion guard");
        }

        ReentrantLock lock = executionLocks.computeIfAbsent(command.userId(), ignored -> new ReentrantLock());
        lock.lock();
        try {
            worldModelEngine.refreshWorldState(command.userId(), "embodied_execution", Map.of("objective", command.objective()));
            UnifiedEmbodiedPerceptionState perceptionState = sensorFusionEngine.buildUnifiedState(command.userId());
            observabilityService.logSensorFusion(command.userId(), perceptionState);

            SpatialMapSnapshot spatialSnapshot = spatialWorldModelingSystem.buildSpatialSnapshot(command.userId(), perceptionState);
            observabilityService.logSpatialModel(command.userId(), spatialSnapshot);

            MotorPlan plan = motorPlanningSystem.buildPlan(command, spatialSnapshot, perceptionState);
            if (plan.steps().size() > maxAllowedSteps) {
                return fallbackReport(command, "Plan exceeded max bounded steps");
            }
            observabilityService.logMotorPlan(command.userId(), plan);

            PhysicalSimulationResult simulation = simulationEngine.simulate(plan, spatialSnapshot);
            observabilityService.logSimulation(command.userId(), simulation);

            SafetyValidationResult safety = safetyGovernanceService.validate(command, plan, simulation, perceptionState);
            observabilityService.logSafetyValidation(command.userId(), safety);

            Map<String, Object> coordination = coordinationService.coordinate(plan, simulation, perceptionState);

            List<TelemetryFrame> telemetry = List.of();
            boolean executed = false;
            boolean emergencyStopped = false;
            String outcome;

            if (!safety.approved()) {
                outcome = "Execution blocked by safety governance";
            } else {
                telemetry = realTimeControlSystem.execute(command.userId(), plan, adapterRegistry, sandboxMode);
                executed = telemetry.stream().anyMatch(frame -> "EXECUTED".equals(frame.status()) || "DRY_RUN_ONLY".equals(frame.status()));
                emergencyStopped = telemetry.stream().anyMatch(frame -> frame.status().contains("EMERGENCY_STOP"));
                outcome = executed ? (sandboxMode ? "Sandbox execution completed" : "Physical execution completed")
                        : "No executable step was completed";
            }

            Map<String, Object> diagnostics = new HashMap<>();
            diagnostics.put("coordination", coordination);
            diagnostics.put("sensorDiagnostics", sensorFusionEngine.diagnostics(command.userId()));
            diagnostics.put("spatialDiagnostics", spatialWorldModelingSystem.diagnostics(command.userId()));
            diagnostics.put("controlDiagnostics", realTimeControlSystem.diagnostics(command.userId()));
            diagnostics.put("supportedProtocols", adapterRegistry.supportedProtocols());

            EmbodiedExecutionReport report = new EmbodiedExecutionReport(
                    "exec-" + command.commandId(),
                    safety.approved(),
                    executed,
                    emergencyStopped,
                    plan,
                    simulation,
                    safety,
                    telemetry,
                    outcome,
                    diagnostics,
                    LocalDateTime.now()
            );

            embodiedMemorySystem.store(command.userId(), report);
            observabilityService.logExecution(command.userId(), report);
            return report;
        } finally {
            depth.decrementAndGet();
            lock.unlock();
        }
    }

    public PhysicalSimulationResult simulate(EmbodiedCommand command) {
        UnifiedEmbodiedPerceptionState perceptionState = sensorFusionEngine.buildUnifiedState(command.userId());
        SpatialMapSnapshot map = spatialWorldModelingSystem.buildSpatialSnapshot(command.userId(), perceptionState);
        MotorPlan plan = motorPlanningSystem.buildPlan(command, map, perceptionState);
        return simulationEngine.simulate(plan, map);
    }

    public UnifiedEmbodiedPerceptionState ingestAndRefresh(Long userId, SensorReading reading) {
        sensorFusionEngine.ingest(userId, reading);
        UnifiedEmbodiedPerceptionState state = sensorFusionEngine.buildUnifiedState(userId);
        observabilityService.logSensorFusion(userId, state);
        return state;
    }

    public void triggerEmergencyStop(Long userId, String reason) {
        realTimeControlSystem.triggerEmergencyStop(userId, reason);
        observabilityService.logEmergencyStop(userId, reason);
    }

    public void clearEmergencyStop(Long userId) {
        realTimeControlSystem.clearEmergencyStop(userId);
    }

    public EmbodiedExecutionReport latest(Long userId) {
        return embodiedMemorySystem.latest(userId);
    }

    public List<EmbodiedExecutionReport> history(Long userId, int limit) {
        return embodiedMemorySystem.history(userId, limit);
    }

    public Map<String, Object> diagnostics(Long userId) {
        Map<String, Object> out = new HashMap<>();
        out.put("enabled", embodiedEnabled);
        out.put("sandboxMode", sandboxMode);
        out.put("maxAllowedSteps", maxAllowedSteps);
        out.put("adapterCount", adapterRegistry.adapterCount());
        out.put("supportedProtocols", adapterRegistry.supportedProtocols());
        out.put("sensorFusion", sensorFusionEngine.diagnostics(userId));
        out.put("spatialModel", spatialWorldModelingSystem.diagnostics(userId));
        out.put("memory", embodiedMemorySystem.diagnostics(userId));
        out.put("control", realTimeControlSystem.diagnostics(userId));
        out.put("worldModel", worldModelEngine.diagnostics(userId));
        return out;
    }

    public Map<String, Object> refreshEmbodiedAwareness(Long userId, String trigger) {
        worldModelEngine.refreshWorldState(userId, "embodied_" + trigger, Map.of());
        UnifiedEmbodiedPerceptionState state = sensorFusionEngine.buildUnifiedState(userId);
        SpatialMapSnapshot map = spatialWorldModelingSystem.buildSpatialSnapshot(userId, state);
        Map<String, Object> awareness = new HashMap<>();
        awareness.put("userId", userId);
        awareness.put("trigger", trigger);
        awareness.put("sensorConfidence", state.confidence());
        awareness.put("anomalyCount", state.anomalies().size());
        awareness.put("spatialObjectCount", map.objects().size());
        awareness.put("timestamp", LocalDateTime.now());
        return awareness;
    }

    private EmbodiedExecutionReport fallbackReport(EmbodiedCommand command, String reason) {
        MotorPlan emptyPlan = new MotorPlan(
                "plan-fallback",
                command.objective(),
                List.of(),
                1.0,
                0.0,
                0.0,
                LocalDateTime.now()
        );
        PhysicalSimulationResult simulation = new PhysicalSimulationResult(
                "sim-fallback",
                false,
                1.0,
                1.0,
                0.0,
                0L,
                List.of(reason),
                List.of("do_not_execute"),
                Map.of()
        );
        SafetyValidationResult safety = new SafetyValidationResult(
                false,
                true,
                List.of(reason),
                List.of("human_review_required"),
                0.0,
                LocalDateTime.now()
        );
        return new EmbodiedExecutionReport(
                "exec-fallback-" + command.commandId(),
                false,
                false,
                realTimeControlSystem.isEmergencyStopped(),
                emptyPlan,
                simulation,
                safety,
                List.of(),
                reason,
                Map.of("fallback", true),
                LocalDateTime.now()
        );
    }

    private Set<Long> collectKnownUsersFromEmbodiedMemory() {
        // Continuous awareness remains bounded by tracking only users that already have embodied history.
        return embodiedMemorySystem.activeUsers().stream().limit(30).collect(java.util.stream.Collectors.toSet());
    }
}
