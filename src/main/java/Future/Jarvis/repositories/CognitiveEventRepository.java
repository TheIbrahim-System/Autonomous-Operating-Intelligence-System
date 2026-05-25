package Future.Jarvis.repositories;

import Future.Jarvis.entities.CognitiveEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository for CognitiveEvent persistence
 */
@Repository
public interface CognitiveEventRepository extends JpaRepository<CognitiveEvent, Long> {
    List<CognitiveEvent> findByUserIdAndProcessedFalseOrderByPriorityDescCreatedAtDesc(Long userId);
    List<CognitiveEvent> findByUserIdAndProcessedTrue(Long userId);
    List<CognitiveEvent> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<CognitiveEvent> findByUserIdAndEventTypeOrderByCreatedAtDesc(Long userId, CognitiveEvent.EventType eventType);
    List<CognitiveEvent> findByUserIdAndCreatedAtAfter(Long userId, LocalDateTime after);
    Long countByUserIdAndProcessedFalse(Long userId);
}

