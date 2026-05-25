package Future.Jarvis.memory.retrieval;

import Future.Jarvis.memory.Memory;

import java.util.List;

public interface MemoryRetrievalStrategy {
    List<Memory> retrieve(String userId, String query, int limit);
    List<Memory> retrieveAndRank(String userId, String query, List<Memory> memoriesToRank, int limit);
}
