package Future.Jarvis.agents.framework.memory;

import lombok.*;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Agent Memory Context
 * Manages agent-local memory including beliefs, observations, and experiences
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AgentMemoryContext {

    private String agentId;
    
    // Agent-local beliefs and knowledge
    private Map<String, Object> localBeliefs;
    private Map<String, Object> observedFacts;
    private List<ExperienceRecord> experiences;
    
    // Shared memory references
    private List<String> sharedMemoryReferences;
    
    // Memory statistics
    private Integer totalMemoryAccesses;
    private Integer successfulRetrieval;
    private Long lastAccessTime;
    private Long createdAt;

    public AgentMemoryContext(String agentId) {
        this.agentId = agentId;
        this.localBeliefs = new ConcurrentHashMap<>();
        this.observedFacts = new ConcurrentHashMap<>();
        this.experiences = Collections.synchronizedList(new ArrayList<>());
        this.sharedMemoryReferences = Collections.synchronizedList(new ArrayList<>());
        this.totalMemoryAccesses = 0;
        this.successfulRetrieval = 0;
        this.createdAt = System.currentTimeMillis();
        this.lastAccessTime = System.currentTimeMillis();
    }

    /**
     * Store a belief
     */
    public void storeBeliefs(String key, Object value) {
        localBeliefs.put(key, value);
        recordAccess();
    }

    /**
     * Retrieve a belief
     */
    public Object getBeliefs(String key) {
        recordAccess();
        if (localBeliefs.containsKey(key)) {
            successfulRetrieval++;
            return localBeliefs.get(key);
        }
        return null;
    }

    /**
     * Record an observation
     */
    public void recordObservation(String key, Object value) {
        observedFacts.put(key, value);
        recordAccess();
    }

    /**
     * Record an experience
     */
    public void recordExperience(ExperienceRecord experience) {
        experiences.add(experience);
        recordAccess();
    }

    /**
     * Get recent experiences
     */
    public List<ExperienceRecord> getRecentExperiences(int limit) {
        recordAccess();
        return experiences.stream()
            .sorted(Comparator.comparing(ExperienceRecord::getTimestamp).reversed())
            .limit(limit)
            .toList();
    }

    /**
     * Reference shared memory
     */
    public void referenceSharedMemory(String memoryId) {
        sharedMemoryReferences.add(memoryId);
        recordAccess();
    }

    /**
     * Record memory access
     */
    private void recordAccess() {
        totalMemoryAccesses++;
        lastAccessTime = System.currentTimeMillis();
    }

    /**
     * Get memory statistics
     */
    public Map<String, Object> getMemoryStats() {
        return Map.of(
            "agentId", agentId,
            "localBeliefCount", localBeliefs.size(),
            "observationCount", observedFacts.size(),
            "experienceCount", experiences.size(),
            "sharedMemoryRefs", sharedMemoryReferences.size(),
            "totalAccesses", totalMemoryAccesses,
            "successfulRetrieval", successfulRetrieval,
            "retrievalSuccessRate", totalMemoryAccesses > 0 ? 
                (double) successfulRetrieval / totalMemoryAccesses : 0.0
        );
    }

    /**
     * Experience Record - tracks what the agent learned
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ExperienceRecord {
        private String experienceId;
        private String agentId;
        private String actionTaken;
        private Map<String, Object> outcome;
        private Double successScore;
        private String context;
        private Long timestamp;
    }
}
