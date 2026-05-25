package Future.Jarvis.metacognition;

import Future.Jarvis.metacognition.model.OptimizationAction;
import Future.Jarvis.metacognition.model.OptimizationProfile;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SelfOptimizationGovernanceServiceTest {

    private final SelfOptimizationGovernanceService governance = new SelfOptimizationGovernanceService();

    @Test
    void rejectsOptimizationTargetingSecuritySurface() {
        OptimizationAction action = new OptimizationAction(
                "1", "TUNE", "security_policy", "a", "b",
                "test", true, true, "PROPOSED", LocalDateTime.now());

        assertFalse(governance.isAllowed(action));
    }

    @Test
    void acceptsBoundedReversibleSafeAction() {
        OptimizationAction action = new OptimizationAction(
                "2", "TUNE", "planning_depth_limit", "4", "3",
                "reduce recursion", true, true, "PROPOSED", LocalDateTime.now());

        assertTrue(governance.isAllowed(action));
    }

    @Test
    void enforcesProfileBounds() {
        OptimizationProfile valid = new OptimizationProfile();
        valid.setPlanningDepthLimit(5);
        valid.setMemoryRetrievalLimit(20);
        assertTrue(governance.withinBounds(valid));

        OptimizationProfile invalid = new OptimizationProfile();
        invalid.setPlanningDepthLimit(50);
        assertFalse(governance.withinBounds(invalid));
    }
}
