package Future.Jarvis.repositories;

import Future.Jarvis.entities.PerceptualMemory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository for PerceptualMemory entities
 * Handles database operations for multimodal perception storage
 */
@Repository
public interface PerceptualMemoryRepository extends JpaRepository<PerceptualMemory, Long> {

    /**
     * Find all perceptual memories for a user
     */
    List<PerceptualMemory> findByUserId(String userId);

    /**
     * Find memories by modality type
     */
    List<PerceptualMemory> findByUserIdAndModality(String userId, String modality);

    /**
     * Find high-confidence memories
     */
    @Query("SELECT pm FROM PerceptualMemory pm WHERE pm.userId = :userId AND pm.confidenceScore >= :minConfidence ORDER BY pm.createdAt DESC")
    List<PerceptualMemory> findHighConfidenceMemories(String userId, Double minConfidence);

    /**
     * Find processed but not indexed memories
     */
    @Query("SELECT pm FROM PerceptualMemory pm WHERE pm.userId = :userId AND pm.isProcessed = true AND pm.isIndexed = false")
    List<PerceptualMemory> findUnindexedMemories(String userId);

    /**
     * Find memories by semantic tags
     */
    @Query("SELECT pm FROM PerceptualMemory pm WHERE pm.userId = :userId AND pm.contextualTags LIKE %:tag%")
    List<PerceptualMemory> findByTag(String userId, String tag);

    /**
     * Find recent memories
     */
    @Query("SELECT pm FROM PerceptualMemory pm WHERE pm.userId = :userId AND pm.createdAt >= :since ORDER BY pm.createdAt DESC")
    List<PerceptualMemory> findRecentMemories(String userId, LocalDateTime since);

    /**
     * Find memories related to specific goal
     */
    List<PerceptualMemory> findByUserIdAndSourceGoalId(String userId, Long goalId);

    /**
     * Find unprocessed memories
     */
    @Query("SELECT pm FROM PerceptualMemory pm WHERE pm.userId = :userId AND pm.isProcessed = false")
    List<PerceptualMemory> findUnprocessedMemories(String userId);

    /**
     * Count memories by modality
     */
    Long countByUserIdAndModality(String userId, String modality);
}

