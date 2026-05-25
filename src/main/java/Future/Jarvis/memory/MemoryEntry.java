package Future.Jarvis.memory;

import java.time.Instant;

/**
 * Represents a single memory entry in a conversation.
 */
public class MemoryEntry {
    public final String role;
    public final String content;
    public final Instant timestamp;

    public MemoryEntry(String role, String content, Instant timestamp) {
        this.role = role;
        this.content = content;
        this.timestamp = timestamp;
    }

    public String content() {
        return content;
    }
}
