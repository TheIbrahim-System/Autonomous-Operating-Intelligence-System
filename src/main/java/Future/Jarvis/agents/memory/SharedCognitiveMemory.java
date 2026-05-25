package Future.Jarvis.agents.memory;

import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Shared Cognitive Memory Space
 * Centralized memory for all agents with synchronization, versioning, and conflict resolution.
 * 
 * Features:
 * - Global shared memory accessible to all agents
 * - Agent-local memory isolation
 * - Task-scoped temporary memory
 * - Memory versioning and history
 * - Conflict detection and resolution
 * - Memory consistency guarantees
 */
@Slf4j
public class SharedCognitiveMemory {

    private final String memoryId;
    
    // Global shared memory (all agents can access)
    private final Map<String, MemoryEntry> globalMemory;
    private final ReadWriteLock globalLock;
    
    // Agent-local memory (isolated per agent)
    private final Map<String, Map<String, MemoryEntry>> agentLocalMemory;
    private final ReadWriteLock localLock;
    
    // Task-scoped memory (temporary, cleaned after task)
    private final Map<String, Map<String, MemoryEntry>> taskScopedMemory;
    private final ReadWriteLock taskLock;
    
    // Memory versioning
    private final Map<String, MemoryVersion> memoryVersions;
    
    // Memory statistics
    private volatile long totalWrites;
    private volatile long totalReads;
    private volatile long conflictDetections;

    public SharedCognitiveMemory() {
        this.memoryId = "MEMORY_" + UUID.randomUUID().toString().substring(0, 8);
        this.globalMemory = new ConcurrentHashMap<>();
        this.globalLock = new ReentrantReadWriteLock();
        this.agentLocalMemory = new ConcurrentHashMap<>();
        this.localLock = new ReentrantReadWriteLock();
        this.taskScopedMemory = new ConcurrentHashMap<>();
        this.taskLock = new ReentrantReadWriteLock();
        this.memoryVersions = new ConcurrentHashMap<>();
        this.totalWrites = 0;
        this.totalReads = 0;
        this.conflictDetections = 0;

        log.info("Shared Cognitive Memory initialized: {}", memoryId);
    }

    // ==================== Global Memory Operations ====================

    /**
     * Write to global memory
     */
    public void writeGlobal(String key, Object value, String agentId) {
        globalLock.writeLock().lock();
        try {
            MemoryEntry entry = MemoryEntry.builder()
                .key(key)
                .value(value)
                .agentId(agentId)
                .timestamp(System.currentTimeMillis())
                .accessCount(0)
                .version(getNextVersion(key))
                .build();

            globalMemory.put(key, entry);
            versionMemoryEntry(key, entry);
            totalWrites++;

            log.debug("Global write: {} by {}", key, agentId);
        } finally {
            globalLock.writeLock().unlock();
        }
    }

    /**
     * Read from global memory
     */
    public Object readGlobal(String key, String agentId) {
        globalLock.readLock().lock();
        try {
            MemoryEntry entry = globalMemory.get(key);
            if (entry != null) {
                entry.recordAccess(agentId);
                totalReads++;
                log.debug("Global read: {} by {}", key, agentId);
                return entry.getValue();
            }
            return null;
        } finally {
            globalLock.readLock().unlock();
        }
    }

    /**
     * Check if global key exists
     */
    public boolean existsGlobal(String key) {
        globalLock.readLock().lock();
        try {
            return globalMemory.containsKey(key);
        } finally {
            globalLock.readLock().unlock();
        }
    }

    // ==================== Agent-Local Memory ====================

    /**
     * Write to agent-local memory (isolated)
     */
    public void writeLocal(String agentId, String key, Object value) {
        localLock.writeLock().lock();
        try {
            Map<String, MemoryEntry> agentMemory = agentLocalMemory.computeIfAbsent(
                agentId, k -> new ConcurrentHashMap<>()
            );

            MemoryEntry entry = MemoryEntry.builder()
                .key(key)
                .value(value)
                .agentId(agentId)
                .timestamp(System.currentTimeMillis())
                .accessCount(0)
                .version(getNextVersion(agentId + ":" + key))
                .build();

            agentMemory.put(key, entry);
            totalWrites++;

            log.debug("Local write: {} in {}", key, agentId);
        } finally {
            localLock.writeLock().unlock();
        }
    }

    /**
     * Read from agent-local memory
     */
    public Object readLocal(String agentId, String key) {
        localLock.readLock().lock();
        try {
            Map<String, MemoryEntry> agentMemory = agentLocalMemory.get(agentId);
            if (agentMemory != null) {
                MemoryEntry entry = agentMemory.get(key);
                if (entry != null) {
                    entry.recordAccess(agentId);
                    totalReads++;
                    return entry.getValue();
                }
            }
            return null;
        } finally {
            localLock.readLock().unlock();
        }
    }

    // ==================== Task-Scoped Memory ====================

    /**
     * Create task scope
     */
    public void createTaskScope(String taskId) {
        taskLock.writeLock().lock();
        try {
            taskScopedMemory.putIfAbsent(taskId, new ConcurrentHashMap<>());
            log.debug("Task scope created: {}", taskId);
        } finally {
            taskLock.writeLock().unlock();
        }
    }

    /**
     * Write to task scope
     */
    public void writeTaskScope(String taskId, String key, Object value, String agentId) {
        taskLock.writeLock().lock();
        try {
            Map<String, MemoryEntry> taskMemory = taskScopedMemory.get(taskId);
            if (taskMemory != null) {
                MemoryEntry entry = MemoryEntry.builder()
                    .key(key)
                    .value(value)
                    .agentId(agentId)
                    .timestamp(System.currentTimeMillis())
                    .accessCount(0)
                    .version(1)
                    .build();

                taskMemory.put(key, entry);
                totalWrites++;
            }
        } finally {
            taskLock.writeLock().unlock();
        }
    }

    /**
     * Read from task scope
     */
    public Object readTaskScope(String taskId, String key) {
        taskLock.readLock().lock();
        try {
            Map<String, MemoryEntry> taskMemory = taskScopedMemory.get(taskId);
            if (taskMemory != null) {
                MemoryEntry entry = taskMemory.get(key);
                if (entry != null) {
                    totalReads++;
                    return entry.getValue();
                }
            }
            return null;
        } finally {
            taskLock.readLock().unlock();
        }
    }

    /**
     * Clean task scope
     */
    public void cleanTaskScope(String taskId) {
        taskLock.writeLock().lock();
        try {
            taskScopedMemory.remove(taskId);
            log.debug("Task scope cleaned: {}", taskId);
        } finally {
            taskLock.writeLock().unlock();
        }
    }

    // ==================== Conflict Detection & Resolution ====================

    /**
     * Detect concurrent modifications
     */
    public boolean detectConflict(String key, int expectedVersion) {
        MemoryVersion version = memoryVersions.get(key);
        if (version != null && version.getVersion() != expectedVersion) {
            conflictDetections++;
            log.warn("Conflict detected for key: {} (expected: {}, actual: {})", 
                key, expectedVersion, version.getVersion());
            return true;
        }
        return false;
    }

    /**
     * Resolve memory conflict using last-write-wins
     */
    public void resolveConflictLWW(String key, Object newValue, String agentId) {
        globalLock.writeLock().lock();
        try {
            writeGlobal(key, newValue, agentId);
            log.info("Conflict resolved for key: {} using LWW strategy", key);
        } finally {
            globalLock.writeLock().unlock();
        }
    }

    // ==================== Memory Versioning ====================

    private int getNextVersion(String key) {
        MemoryVersion version = memoryVersions.computeIfAbsent(key, k -> new MemoryVersion(key, 1));
        int currentVersion = version.getVersion();
        version.incrementVersion();
        return currentVersion;
    }

    private void versionMemoryEntry(String key, MemoryEntry entry) {
        memoryVersions.computeIfAbsent(key, k -> new MemoryVersion(key, entry.getVersion()));
    }

    public int getMemoryVersion(String key) {
        MemoryVersion version = memoryVersions.get(key);
        return version != null ? version.getVersion() : 0;
    }

    // ==================== Statistics & Monitoring ====================

    /**
     * Get memory statistics
     */
    public Map<String, Object> getMemoryStats() {
        return Map.of(
            "memoryId", memoryId,
            "globalMemorySize", globalMemory.size(),
            "agentLocalMemorySize", agentLocalMemory.size(),
            "taskScopedMemorySize", taskScopedMemory.size(),
            "totalWrites", totalWrites,
            "totalReads", totalReads,
            "conflictDetections", conflictDetections,
            "readWriteRatio", totalWrites > 0 ? (double) totalReads / totalWrites : 0.0
        );
    }

    /**
     * Get agent memory isolation status
     */
    public Map<String, Object> getAgentMemoryStatus(String agentId) {
        localLock.readLock().lock();
        try {
            Map<String, MemoryEntry> agentMemory = agentLocalMemory.get(agentId);
            if (agentMemory != null) {
                return Map.of(
                    "agentId", agentId,
                    "localMemorySize", agentMemory.size(),
                    "entries", agentMemory.keySet()
                );
            }
            return Map.of("agentId", agentId, "localMemorySize", 0);
        } finally {
            localLock.readLock().unlock();
        }
    }

    // ==================== Memory Entry ====================

    /**
     * Memory Entry - represents a single memory item
     */
    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    @lombok.Builder
    private static class MemoryEntry {
        private String key;
        private Object value;
        private String agentId;
        private long timestamp;
        private int accessCount;
        private int version;

        public void recordAccess(String agentId) {
            this.accessCount++;
        }
    }

    /**
     * Memory Version - tracks version history
     */
    private static class MemoryVersion {
        private final String key;
        private int version;

        public MemoryVersion(String key, int initialVersion) {
            this.key = key;
            this.version = initialVersion;
        }

        public void incrementVersion() {
            this.version++;
        }

        public int getVersion() {
            return version;
        }
    }
}
