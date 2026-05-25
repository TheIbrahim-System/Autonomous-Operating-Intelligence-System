package Future.Jarvis.repositories;

import Future.Jarvis.memory.Memory;
import Future.Jarvis.memory.MemoryType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface JpaMemoryRepository extends JpaRepository<Memory, String> { // Memory ID is String now
    List<Memory> findByUserIdAndType(String userId, MemoryType type);
    List<Memory> findAllByUserId(String userId);
    void deleteAllByUserId(String userId);
}
