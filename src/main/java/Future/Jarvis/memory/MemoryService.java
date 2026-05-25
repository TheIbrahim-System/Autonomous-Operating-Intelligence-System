package Future.Jarvis.memory;

import Future.Jarvis.repositories.JpaMemoryRepository; // Changed import to the new JPA repository
import Future.Jarvis.memory.retrieval.MemoryRetrievalStrategy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MemoryService {
    private final JpaMemoryRepository memoryRepository; // Injected the new JPA repository
    private final MemoryRetrievalStrategy memoryRetrievalStrategy; // Inject the retrieval strategy

    public Memory saveMemory(String userId, MemoryType type, String content, Map<String, Object> metadata) {
        Memory memory = new Memory(userId, type, content, metadata);
        return memoryRepository.save(memory);
    }

    public List<Memory> getMemoriesByUserIdAndType(String userId, MemoryType type) {
        return memoryRepository.findByUserIdAndType(userId, type);
    }

    public List<Memory> getAllMemoriesByUserId(String userId) {
        return memoryRepository.findAllByUserId(userId);
    }

    public void deleteMemory(String userId, MemoryType type) {
        memoryRepository.findByUserIdAndType(userId, type)
                .forEach(memory -> memoryRepository.delete(memory.getId()));
    }

    public void deleteAllMemoriesForUser(String userId) {
        memoryRepository.deleteAllByUserId(userId);
    }

    // --- Specific methods for common memory operations ---

    public void addUserInput(String userId, String input) {
        saveMemory(userId, MemoryType.SHORT_TERM, input, Map.of("role", "user"));
    }

    public void addAgentOutput(String userId, String output) {
        saveMemory(userId, MemoryType.SHORT_TERM, output, Map.of("role", "assistant"));
    }

    /**
     * Builds a context string for the AI, optionally using a query for retrieval.
     * If a query is provided, it will retrieve relevant memories. Otherwise, it will
     * default to recent short-term memories.
     * @param userId The ID of the user.
     * @param query An optional query to retrieve relevant memories.
     * @param limit The maximum number of memories to include in the context.
     * @return A string representing the AI context.
     */
    public String buildContext(String userId, String query, int limit) {
        List<Memory> relevantMemories;
        if (query != null && !query.trim().isEmpty()) {
            relevantMemories = memoryRetrievalStrategy.retrieve(userId, query, limit);
        } else {
            // Default to recent short-term memories if no query is provided
            relevantMemories = getMemoriesByUserIdAndType(userId, MemoryType.SHORT_TERM).stream()
                                .sorted((m1, m2) -> m2.getCreatedAt().compareTo(m1.getCreatedAt())) // Most recent first
                                .limit(limit)
                                .collect(Collectors.toList());
        }

        return relevantMemories.stream()
                .map(memory -> {
                    String role = (String) memory.getMetadata().getOrDefault("role", "system");
                    return role + ": " + memory.getContent();
                })
                .collect(Collectors.joining("\n"));
    }

    // Overload for backward compatibility or simpler calls without query/limit
    public String buildContext(String userId) {
        // Default limit for context building
        return buildContext(userId, null, 10); // Example: retrieve up to 10 recent memories
    }

    // Methods for Long-Term Memory
    public Memory saveLongTermMemory(String userId, String content, Map<String, Object> metadata) {
        return saveMemory(userId, MemoryType.LONG_TERM, content, metadata);
    }

    public List<Memory> getLongTermMemories(String userId) {
        return getMemoriesByUserIdAndType(userId, MemoryType.LONG_TERM);
    }

    // Methods for Semantic Memory
    public Memory saveSemanticMemory(String userId, String content, Map<String, Object> metadata) {
        return saveMemory(userId, MemoryType.SEMANTIC, content, metadata);
    }

    public List<Memory> getSemanticMemories(String userId) {
        return getMemoriesByUserIdAndType(userId, MemoryType.SEMANTIC);
    }

    /**
     * Retrieves relevant memories based on a query, using the configured retrieval strategy.
     * @param userId The ID of the user.
     * @param query The query string for memory retrieval.
     * @param limit The maximum number of memories to retrieve.
     * @return A list of relevant memories.
     */
    public List<Memory> retrieveRelevantMemories(String userId, String query, int limit) {
        return memoryRetrievalStrategy.retrieve(userId, query, limit);
    }
}
