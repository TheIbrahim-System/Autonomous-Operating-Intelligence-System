package Future.Jarvis.embodied.adapters;

import Future.Jarvis.embodied.model.MotorPlanStep;

public interface HardwareAdapter {
    String adapterId();
    String protocol();
    boolean supportsDeviceType(String deviceType);
    AdapterExecutionResult execute(MotorPlanStep step);
}
