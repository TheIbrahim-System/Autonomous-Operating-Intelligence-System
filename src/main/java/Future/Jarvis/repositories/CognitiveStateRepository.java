package Future.Jarvis.repositories;

import Future.Jarvis.entities.CognitiveState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository for CognitiveState persistence
 */
@Repository
public interface CognitiveStateRepository extends JpaRepository<CognitiveState, Long> {
    Optional<CognitiveState> findByUserId(Long userId);
}

