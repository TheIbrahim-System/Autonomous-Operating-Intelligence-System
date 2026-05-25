package Future.Jarvis.repositories;

import Future.Jarvis.entities.MultimodalContext;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository for MultimodalContext entities
 * Handles database operations for fused multimodal understanding
 */
@Repository
public interface MultimodalContextRepository extends JpaRepository<MultimodalContext, Long> {

    /**
     * Find all multimodal contexts for a user
     */
    List<MultimodalContext> findByUserId(String userId);

    /**
     * Find contexts by fusion type
     */
    List<MultimodalContext> findByUserIdAndFusionType(String userId, String fusionType);

    /**
     * Find valid (non-expired) contexts for a user
     */
    @Query("SELECT mc FROM MultimodalContext mc WHERE mc.userId = :userId AND (mc.expiredAt IS NULL OR mc.expiredAt > CURRENT_TIMESTAMP) ORDER BY mc.createdAt DESC")
    List<MultimodalContext> findValidContexts(String userId);

    /**
     * Find contexts by confidence threshold
     */
    @Query("SELECT mc FROM MultimodalContext mc WHERE mc.userId = :userId AND mc.overallConfidence >= :minConfidence ORDER BY mc.createdAt DESC")
    List<MultimodalContext> findHighConfidenceContexts(String userId, Double minConfidence);

    /**
     * Find contexts related to specific goal
     */
    List<MultimodalContext> findByUserIdAndAssociatedGoalId(String userId, Long goalId);

    /**
     * Find most recent context
     */
    @Query("SELECT mc FROM MultimodalContext mc WHERE mc.userId = :userId ORDER BY mc.createdAt DESC LIMIT 1")
    Optional<MultimodalContext> findMostRecentContext(String userId);

    /**
     * Find contexts created since specific time
     */
    @Query("SELECT mc FROM MultimodalContext mc WHERE mc.userId = :userId AND mc.createdAt >= :since ORDER BY mc.createdAt DESC")
    List<MultimodalContext> findContextsSince(String userId, LocalDateTime since);

    /**
     * Find rich contexts (multiple modalities)
     */
    @Query("SELECT mc FROM MultimodalContext mc WHERE mc.userId = :userId AND SIZE(mc.includedModalities) >= :minModalities ORDER BY mc.createdAt DESC")
    List<MultimodalContext> findRichContexts(String userId, Integer minModalities);

    /**
     * Find contexts by included modality
     */
    @Query("SELECT mc FROM MultimodalContext mc WHERE mc.userId = :userId AND :modality MEMBER OF mc.includedModalities")
    List<MultimodalContext> findContextsByIncludedModality(String userId, String modality);
}

