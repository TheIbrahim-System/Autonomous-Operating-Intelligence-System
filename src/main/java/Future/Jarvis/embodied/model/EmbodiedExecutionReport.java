package Future.Jarvis.embodied.model;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record EmbodiedExecutionReport(
        String executionId,
        boolean approved,
        boolean executed,
        boolean stoppedByEmergency,
        MotorPlan plan,
        PhysicalSimulationResult simulation,
        SafetyValidationResult safety,
        List<TelemetryFrame> telemetry,
        String outcome,
        Map<String, Object> diagnostics,
        LocalDateTime createdAt
) {}
