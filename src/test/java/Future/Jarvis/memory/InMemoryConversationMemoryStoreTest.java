package Future.Jarvis.memory;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InMemoryConversationMemoryStoreTest {
    @Test
    void isolatesMemoryByUser() {
        InMemoryConversationMemoryStore store = new InMemoryConversationMemoryStore(2);
        store.append(1L, new MemoryEntry("user", "a", Instant.now()));
        store.append(2L, new MemoryEntry("user", "b", Instant.now()));

        assertEquals(1, store.getRecent(1L).size());
        assertEquals("a", store.getRecent(1L).get(0).content());
        assertEquals("b", store.getRecent(2L).get(0).content());
    }

    @Test
    void enforcesMemoryLimit() {
        InMemoryConversationMemoryStore store = new InMemoryConversationMemoryStore(2);
        store.append(1L, new MemoryEntry("user", "a", Instant.now()));
        store.append(1L, new MemoryEntry("assistant", "b", Instant.now()));
        store.append(1L, new MemoryEntry("user", "c", Instant.now()));

        assertEquals(2, store.getRecent(1L).size());
        assertEquals("b", store.getRecent(1L).get(0).content());
    }
}
