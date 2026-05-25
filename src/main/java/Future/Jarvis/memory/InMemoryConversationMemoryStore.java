package Future.Jarvis.memory;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simple in-memory implementation of conversation memory store.
 * Stores conversation entries per user with a maximum capacity.
 */
public class InMemoryConversationMemoryStore {

    private final Map<Long, List<MemoryEntry>> userMemories = new ConcurrentHashMap<>();
    private final int maxEntriesPerUser;

    public InMemoryConversationMemoryStore(int maxEntriesPerUser) {
        this.maxEntriesPerUser = maxEntriesPerUser;
    }

    /**
     * Appends a memory entry for a user.
     * Enforces the maximum capacity by removing oldest entries.
     */
    public void append(Long userId, MemoryEntry entry) {
        List<MemoryEntry> userEntries = userMemories.computeIfAbsent(
                userId, k -> Collections.synchronizedList(new ArrayList<>())) ;

        synchronized (userEntries) {
            userEntries.add(entry);
            if (userEntries.size() > maxEntriesPerUser) {
                userEntries.remove(0); // Remove oldest
            }
        }
    }

    /**
     * Gets the most recent memory entries for a user.
     */
    public List<MemoryEntry> getRecent(Long userId) {
        List<MemoryEntry> entries = userMemories.get(userId);
        if (entries == null) {
            return new ArrayList<>();
        }
        synchronized (entries) {
            return new ArrayList<>(entries);
        }
    }
}
