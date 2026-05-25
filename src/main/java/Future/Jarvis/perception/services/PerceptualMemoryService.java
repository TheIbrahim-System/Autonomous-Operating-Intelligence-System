package Future.Jarvis.perception.services;

import Future.Jarvis.entities.PerceptualMemory;
import Future.Jarvis.repositories.PerceptualMemoryRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Perceptual Memory System
 *
 * Bridges perception and memory layers.
 * Stores, retrieves, and manages multimodal perceptual experiences.
 */
@Slf4j
@Service
public class PerceptualMemoryService {

    @Autowired
    private PerceptualMemoryRepository perceptualMemoryRepository;

    /**
     * Store a perceptual memory
     */
    public PerceptualMemory storePerception(String userId, String modality, byte[] binaryContent,
                                           String textualContent, String sourceDevice) {
        log.info("Storing {} perception for user: {}", modality, userId);

        PerceptualMemory memory = PerceptualMemory.builder()
            .userId(userId)
            .modality(modality)
            .binaryContent(binaryContent)
            .textualContent(textualContent)
            .sourceDevice(sourceDevice)
            .confidenceScore(0.8)
            .isProcessed(false)
            .isIndexed(false)
            .createdAt(LocalDateTime.now())
            .build();

        PerceptualMemory saved = perceptualMemoryRepository.save(memory);
        log.debug("Perception stored: {}", saved.getId());
        return saved;
    }

    /**
     * Retrieve recent perceptions by modality
     */
    public List<PerceptualMemory> getRecentPerceptions(String userId, String modality, int limit) {
        List<PerceptualMemory> memories = perceptualMemoryRepository.findByUserIdAndModality(userId, modality);

        // Sort by recency and return top N
        return memories.stream()
            .sorted(Comparator.comparing(PerceptualMemory::getCreatedAt).reversed())
            .limit(limit)
            .toList();
    }

    /**
     * Get high-confidence memories for reliable recall
     */
    public List<PerceptualMemory> getHighConfidenceMemories(String userId, Double threshold) {
        return perceptualMemoryRepository.findHighConfidenceMemories(userId, threshold);
    }

    /**
     * Find memories related to specific goal
     */
    public List<PerceptualMemory> getGoalRelatedPerceptions(String userId, Long goalId) {
        return perceptualMemoryRepository.findByUserIdAndSourceGoalId(userId, goalId);
    }

    /**
     * Mark perception as processed by AI
     */
    public void markPerceptionProcessed(Long memoryId) {
        PerceptualMemory memory = perceptualMemoryRepository.findById(memoryId).orElse(null);
        if (memory != null) {
            memory.markProcessed();
            perceptualMemoryRepository.save(memory);
            log.debug("Perception marked processed: {}", memoryId);
        }
    }

    /**
     * Mark perception as indexed for semantic search
     */
    public void markPerceptionIndexed(Long memoryId) {
        PerceptualMemory memory = perceptualMemoryRepository.findById(memoryId).orElse(null);
        if (memory != null) {
            memory.markIndexed();
            perceptualMemoryRepository.save(memory);
            log.debug("Perception marked indexed: {}", memoryId);
        }
    }

    /**
     * Record access to a perceptual memory
     */
    public void recordMemoryAccess(Long memoryId) {
        PerceptualMemory memory = perceptualMemoryRepository.findById(memoryId).orElse(null);
        if (memory != null) {
            memory.recordAccess();
            perceptualMemoryRepository.save(memory);
        }
    }

    /**
     * Get memory strength (considers recency and confidence)
     */
    public Double getMemoryStrength(Long memoryId) {
        PerceptualMemory memory = perceptualMemoryRepository.findById(memoryId).orElse(null);
        if (memory == null) return 0.0;
        return memory.calculateMemoryStrength();
    }

    /**
     * Get perception statistics for user
     */
    public Map<String, Object> getPerceptionStatistics(String userId) {
        List<PerceptualMemory> allMemories = perceptualMemoryRepository.findByUserId(userId);

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalPerceptions", allMemories.size());
        stats.put("byModality", new HashMap<String, Long>() {{
            put("VOICE", perceptualMemoryRepository.countByUserIdAndModality(userId, "VOICE"));
            put("IMAGE", perceptualMemoryRepository.countByUserIdAndModality(userId, "IMAGE"));
            put("SCREENSHOT", perceptualMemoryRepository.countByUserIdAndModality(userId, "SCREENSHOT"));
            put("DOCUMENT", perceptualMemoryRepository.countByUserIdAndModality(userId, "DOCUMENT"));
        }});
        stats.put("processedCount", allMemories.stream().filter(PerceptualMemory::getIsProcessed).count());
        stats.put("indexedCount", allMemories.stream().filter(PerceptualMemory::getIsIndexed).count());

        Double avgConfidence = allMemories.stream()
            .mapToDouble(m -> m.getConfidenceScore() != null ? m.getConfidenceScore() : 0.5)
            .average()
            .orElse(0.5);
        stats.put("averageConfidence", avgConfidence);

        return stats;
    }

    /**
     * Search perceptions by semantic tags
     */
    public List<PerceptualMemory> searchByTags(String userId, String... tags) {
        List<PerceptualMemory> results = new ArrayList<>();

        for (String tag : tags) {
            results.addAll(perceptualMemoryRepository.findByTag(userId, tag));
        }

        // Remove duplicates and sort by recency
        return results.stream()
            .distinct()
            .sorted(Comparator.comparing(PerceptualMemory::getCreatedAt).reversed())
            .toList();
    }

    /**
     * Get unprocessed perceptions for batch processing
     */
    public List<PerceptualMemory> getUnprocessedPerceptions(String userId) {
        return perceptualMemoryRepository.findUnprocessedMemories(userId);
    }

    /**
     * Cleanup old perceptions (retention policy)
     */
    public void cleanupOldPerceptions(String userId, int daysToKeep) {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(daysToKeep);
        List<PerceptualMemory> allMemories = perceptualMemoryRepository.findByUserId(userId);

        List<PerceptualMemory> toDelete = allMemories.stream()
            .filter(m -> m.getCreatedAt().isBefore(cutoff) && m.getIsProcessed())
            .toList();

        if (!toDelete.isEmpty()) {
            perceptualMemoryRepository.deleteAll(toDelete);
            log.info("Cleaned up {} old perceptions for user: {}", toDelete.size(), userId);
        }
    }

    /**
     * Calculate total storage used by perceptions
     */
    public Long calculateStorageUsed(String userId) {
        List<PerceptualMemory> memories = perceptualMemoryRepository.findByUserId(userId);

        return memories.stream()
            .mapToLong(m -> {
                long size = 0;
                if (m.getBinaryContent() != null) size += m.getBinaryContent().length;
                if (m.getTextualContent() != null) size += m.getTextualContent().length();
                if (m.getExtractedMetadata() != null) size += m.getExtractedMetadata().length();
                return size;
            })
            .sum();
    }
}

