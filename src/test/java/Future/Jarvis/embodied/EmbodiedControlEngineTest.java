package Future.Jarvis.embodied;

import Future.Jarvis.embodied.model.EmbodiedCommand;
import Future.Jarvis.embodied.model.SensorReading;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "jarvis.embodied.enabled=true",
        "jarvis.embodied.sandbox-mode=true",
        "jarvis.embodied.cycle.interval-ms=3600000"
})
@ActiveProfiles("test")
class EmbodiedControlEngineTest {

    @Autowired
    private EmbodiedControlEngine embodiedControlEngine;

    @Test
    void executeProducesBoundedExplainableReport() {
        Long userId = Math.abs(System.nanoTime() % 1_000_000L) + 40_000L;
        embodiedControlEngine.ingestAndRefresh(userId, reading("vision-cam", "vision",
                Map.of("object", "notebook", "zone", "desk_zone", "x", 1.2, "y", 2.3), 0.9));
        embodiedControlEngine.ingestAndRefresh(userId, reading("depth-01", "depth",
                Map.of("object", "notebook", "zone", "desk_zone", "x", 1.2, "y", 2.3, "z", 0.7), 0.86));

        EmbodiedCommand command = new EmbodiedCommand(
                "cmd-embodied-1",
                userId,
                "Bring notebook from desk",
                "notebook",
                "study_zone",
                "robotic_arm",
                0.7,
                false,
                Map.of("priority", "high"),
                LocalDateTime.now()
        );

        var report = embodiedControlEngine.execute(command);

        assertNotNull(report);
        assertTrue(report.approved());
        assertTrue(report.executed());
        assertNotNull(report.plan());
        assertFalse(report.plan().steps().isEmpty());
        assertTrue(report.plan().steps().size() <= 12);
        assertNotNull(report.simulation());
        assertTrue(report.simulation().collisionProbability() >= 0.0 && report.simulation().collisionProbability() <= 1.0);
        assertTrue(report.simulation().failureProbability() >= 0.0 && report.simulation().failureProbability() <= 1.0);
    }

    @Test
    void emergencyStopInterruptsExecutionImmediately() {
        Long userId = Math.abs(System.nanoTime() % 1_000_000L) + 50_000L;
        embodiedControlEngine.ingestAndRefresh(userId, reading("vision-cam", "vision",
                Map.of("object", "toolbox", "zone", "lab_zone", "x", 2.1, "y", 0.5), 0.92));
        embodiedControlEngine.ingestAndRefresh(userId, reading("depth-02", "depth",
                Map.of("object", "toolbox", "zone", "lab_zone", "x", 2.1, "y", 0.5, "z", 0.4), 0.88));
        embodiedControlEngine.triggerEmergencyStop(userId, "test-interrupt");

        EmbodiedCommand command = new EmbodiedCommand(
                "cmd-emergency-1",
                userId,
                "Move toolbox to shelf",
                "toolbox",
                "storage_zone",
                "robotic_arm",
                0.6,
                false,
                Map.of(),
                LocalDateTime.now()
        );

        var report = embodiedControlEngine.execute(command);
        embodiedControlEngine.clearEmergencyStop(userId);

        assertNotNull(report);
        assertTrue(report.approved());
        assertFalse(report.executed());
        assertTrue(report.stoppedByEmergency());
        assertTrue(report.telemetry().stream().anyMatch(frame -> frame.status().contains("EMERGENCY_STOP")));
    }

    @Test
    void simulationRemainsBoundedAndFeasibilityIsExplainable() {
        Long userId = Math.abs(System.nanoTime() % 1_000_000L) + 60_000L;
        embodiedControlEngine.ingestAndRefresh(userId, reading("vision-03", "vision",
                Map.of("object", "sample_box", "zone", "zone_a", "x", 0.4, "y", 1.5), 0.8));
        embodiedControlEngine.ingestAndRefresh(userId, reading("depth-03", "depth",
                Map.of("object", "sample_box", "zone", "zone_a", "x", 0.4, "y", 1.5, "z", 0.3), 0.82));

        EmbodiedCommand command = new EmbodiedCommand(
                "cmd-sim-1",
                userId,
                "Relocate sample box",
                "sample_box",
                "zone_c",
                "mobile_base",
                0.8,
                false,
                Map.of(),
                LocalDateTime.now()
        );

        var simulation = embodiedControlEngine.simulate(command);
        assertNotNull(simulation);
        assertTrue(simulation.collisionProbability() >= 0.0 && simulation.collisionProbability() <= 1.0);
        assertTrue(simulation.failureProbability() >= 0.0 && simulation.failureProbability() <= 1.0);
        assertTrue(simulation.energyUsage() >= 0.0);
        assertTrue(simulation.projectedDurationMs() >= 0L);
        assertFalse(simulation.alternatives().isEmpty());
    }

    private SensorReading reading(String sensorId, String type, Map<String, Object> reading, double confidence) {
        return new SensorReading(sensorId, type, "test", reading, confidence, LocalDateTime.now());
    }
}
