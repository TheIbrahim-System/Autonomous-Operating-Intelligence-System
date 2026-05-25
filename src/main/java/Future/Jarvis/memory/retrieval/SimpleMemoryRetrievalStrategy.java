package Future.Jarvis.memory.retrieval;

import Future.Jarvis.memory.Memory;
import Future.Jarvis.memory.repository.MemoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class SimpleMemoryRetrievalStrategy implements MemoryRetrievalStrategy {

    private final MemoryRepository memoryRepository;

    @Override
    public List<Memory> retrieve(String userId, String query, int limit) {
        // For a simple strategy, we'll retrieve all memories for the user and then filter/rank
        // In a more advanced system, this would involve semantic search or indexed retrieval
        List<Memory> allUserMemories = memoryRepository.findAllByUserId(userId);

        // Simple keyword-based filtering (case-insensitive)
        String lowerCaseQuery = query.toLowerCase();
        List<Memory> filteredMemories = allUserMemories.stream()
                .filter(memory -> memory.getContent().toLowerCase().contains(lowerCaseQuery) ||
                                   (memory.getMetadata() != null &&
                                    memory.getMetadata().values().stream()
                                            .anyMatch(value -> value != null && value.toString().toLowerCase().contains(lowerCaseQuery))))
                .collect(Collectors.toList());

        // Rank and limit
        return retrieveAndRank(userId, query, filteredMemories, limit);
    }

    @Override
    public List<Memory> retrieveAndRank(String userId, String query, List<Memory> memoriesToRank, int limit) {
        // Simple ranking: most recent first
        return memoriesToRank.stream()
                .sorted(Comparator.comparing(Memory::getCreatedAt).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }
}
