package Future.Jarvis.repositories;

import Future.Jarvis.entities.EnvironmentalEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository for EnvironmentalEvent entities
 * Handles database operations for perceptual environmental events
 */
@Repository
public interface EnvironmentalEventRepository extends JpaRepository<EnvironmentalEvent, Long> {

    /**
     * Find all events for a user
     */
    List<EnvironmentalEvent> findByUserId(String userId);

    /**
     * Find events by type
     */
    List<EnvironmentalEvent> findByUserIdAndEventType(String userId, String eventType);

    /**
     * Find pending (unprocessed) events
     */
    @Query("SELECT ee FROM EnvironmentalEvent ee WHERE ee.userId = :userId AND ee.processingCompleted = false ORDER BY ee.eventTimestamp DESC")
    List<EnvironmentalEvent> findPendingEvents(String userId);

    /**
     * Find high-priority events
     */
    @Query("SELECT ee FROM EnvironmentalEvent ee WHERE ee.userId = :userId AND ee.requiresImmediateAttention = true AND ee.processingCompleted = false ORDER BY ee.eventTimestamp DESC")
    List<EnvironmentalEvent> findHighPriorityEvents(String userId);

    /**
     * Find events by intensity threshold
     */
    @Query("SELECT ee FROM EnvironmentalEvent ee WHERE ee.userId = :userId AND ee.intensity >= :minIntensity ORDER BY ee.eventTimestamp DESC")
    List<EnvironmentalEvent> findIntenseEvents(String userId, Double minIntensity);

    /**
     * Find recent events
     */
    @Query("SELECT ee FROM EnvironmentalEvent ee WHERE ee.userId = :userId AND ee.eventTimestamp >= :since ORDER BY ee.eventTimestamp DESC")
    List<EnvironmentalEvent> findRecentEvents(String userId, LocalDateTime since);

    /**
     * Find events related to specific goal
     */
    @Query("SELECT ee FROM EnvironmentalEvent ee WHERE ee.userId = :userId AND ee.triggeringGoal = :goalId")
    List<EnvironmentalEvent> findEventsByGoal(String userId, String goalId);

    /**
     * Find events from specific source
     */
    List<EnvironmentalEvent> findByUserIdAndSourceApplication(String userId, String sourceApplication);

    /**
     * Find unprocessed events sorted by time
     */
    @Query("SELECT ee FROM EnvironmentalEvent ee WHERE ee.userId = :userId AND ee.processingCompleted = false ORDER BY ee.intensity DESC, ee.eventTimestamp DESC")
    List<EnvironmentalEvent> findUnprocessedByPriority(String userId);

    /**
     * Count pending events
     */
    @Query("SELECT COUNT(ee) FROM EnvironmentalEvent ee WHERE ee.userId = :userId AND ee.processingCompleted = false")
    Long countPendingEvents(String userId);

    /**
     * Find oldest unprocessed event
     */
    @Query("SELECT ee FROM EnvironmentalEvent ee WHERE ee.userId = :userId AND ee.processingCompleted = false ORDER BY ee.eventTimestamp ASC LIMIT 1")
    Optional<EnvironmentalEvent> findOldestPendingEvent(String userId);
}

