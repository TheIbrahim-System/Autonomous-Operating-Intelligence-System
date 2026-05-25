package Future.Jarvis.repositories;

import Future.Jarvis.entities.Tasks;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TaskRepository extends JpaRepository<Tasks, Long> {
    Optional<Tasks> findByIdAndUserId(Long id, Long userId);

    List<Tasks> findByUserId(Long userId);
}
