package Future.Jarvis.embodied;

import Future.Jarvis.embodied.adapters.AdapterExecutionResult;
import Future.Jarvis.embodied.adapters.HardwareAdapter;
import Future.Jarvis.embodied.adapters.HardwareAdapterRegistry;
import Future.Jarvis.embodied.model.MotorPlan;
import Future.Jarvis.embodied.model.MotorPlanStep;
import Future.Jarvis.embodied.model.TelemetryFrame;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class RealTimeControlSystem {

    private final AtomicBoolean emergencyStop = new AtomicBoolean(false);
    private final Map<Long, String> emergencyReasons = new ConcurrentHashMap<>();
    private static final int MAX_TELEMETRY = 200;

    public List<TelemetryFrame> execute(Long userId,
                                        MotorPlan plan,
                                        HardwareAdapterRegistry adapterRegistry,
                                        boolean dryRun) {
        List<TelemetryFrame> telemetry = new ArrayList<>();
        if (emergencyStop.get()) {
            telemetry.add(new TelemetryFrame(
                    frameId(),
                    plan.planId(),
                    "none",
                    "none",
                    "INTERRUPTED_EMERGENCY_STOP",
                    Map.of("reason", emergencyReasons.getOrDefault(userId, "unspecified")),
                    LocalDateTime.now()
            ));
            return telemetry;
        }

        if (dryRun) {
            telemetry.add(new TelemetryFrame(
                    "frame-dryrun",
                    plan.planId(),
                    "none",
                    "simulated",
                    "DRY_RUN_ONLY",
                    Map.of("reason", "sandbox_mode"),
                    LocalDateTime.now()
            ));
            return telemetry;
        }

        for (MotorPlanStep step : plan.steps()) {
            if (emergencyStop.get()) {
                telemetry.add(new TelemetryFrame(
                        frameId(),
                        plan.planId(),
                        step.stepId(),
                        "none",
                        "INTERRUPTED_EMERGENCY_STOP",
                        Map.of("reason", emergencyReasons.getOrDefault(userId, "unspecified")),
                        LocalDateTime.now()
                ));
                break;
            }

            HardwareAdapter adapter = adapterRegistry.findForDeviceType(step.deviceType()).orElse(null);
            if (adapter == null) {
                telemetry.add(new TelemetryFrame(
                        frameId(),
                        plan.planId(),
                        step.stepId(),
                        "none",
                        "NO_ADAPTER_FOUND",
                        Map.of("deviceType", step.deviceType()),
                        LocalDateTime.now()
                ));
                continue;
            }

            AdapterExecutionResult result = adapter.execute(step);
            telemetry.add(new TelemetryFrame(
                    frameId(),
                    plan.planId(),
                    step.stepId(),
                    adapter.adapterId(),
                    result.status(),
                    Map.of(
                            "success", result.success(),
                            "latencyMs", result.latencyMs(),
                            "metadata", result.metadata()
                    ),
                    LocalDateTime.now()
            ));
        }

        if (telemetry.size() > MAX_TELEMETRY) {
            return telemetry.subList(0, MAX_TELEMETRY);
        }
        return telemetry;
    }

    public void triggerEmergencyStop(Long userId, String reason) {
        emergencyReasons.put(userId, reason == null || reason.isBlank() ? "manual" : reason);
        emergencyStop.set(true);
    }

    public void clearEmergencyStop(Long userId) {
        emergencyReasons.remove(userId);
        emergencyStop.set(false);
    }

    public boolean isEmergencyStopped() {
        return emergencyStop.get();
    }

    public Map<String, Object> diagnostics(Long userId) {
        Map<String, Object> diagnostics = new HashMap<>();
        diagnostics.put("emergencyStop", emergencyStop.get());
        diagnostics.put("reason", emergencyReasons.get(userId));
        return diagnostics;
    }

    private String frameId() {
        return "frame-" + System.nanoTime();
    }
}
