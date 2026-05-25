package Future.Jarvis.repositories;

import Future.Jarvis.entities.Goal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for Goal persistence
 */
@Repository
public interface GoalRepository extends JpaRepository<Goal, Long> {
    List<Goal> findByUserIdAndStatus(Long userId, Goal.GoalStatus status);
    List<Goal> findByUserIdOrderByPriorityDescCreatedAtDesc(Long userId);
    List<Goal> findByUserId(Long userId);
    Optional<Goal> findByIdAndUserId(Long goalId, Long userId);
    List<Goal> findByUserIdAndPriority(Long userId, Goal.GoalPriority priority);
    Long countByUserIdAndStatus(Long userId, Goal.GoalStatus status);
}

