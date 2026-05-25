package Future.Jarvis.embodied.adapters;

import Future.Jarvis.embodied.model.MotorPlanStep;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Component
public class SimulatedHardwareAdapter implements HardwareAdapter {

    private static final Set<String> SUPPORTED_TYPES = Set.of(
            "robotic_arm", "drone", "iot_device", "mobile_base", "gripper");

    @Override
    public String adapterId() {
        return "simulated-unified-adapter";
    }

    @Override
    public String protocol() {
        return "simulated";
    }

    @Override
    public boolean supportsDeviceType(String deviceType) {
        if (deviceType == null) {
            return true;
        }
        return SUPPORTED_TYPES.contains(deviceType.toLowerCase(Locale.ROOT));
    }

    @Override
    public AdapterExecutionResult execute(MotorPlanStep step) {
        double velocity = step.maxVelocity();
        boolean success = velocity <= 1.2 && step.riskScore() < 0.85;
        String status = success ? "EXECUTED" : "REJECTED_SIMULATED_SAFETY";
        return new AdapterExecutionResult(
                success,
                status,
                25L,
                Map.of(
                        "adapter", adapterId(),
                        "protocol", protocol(),
                        "stepId", step.stepId(),
                        "action", step.action()
                )
        );
    }
}
