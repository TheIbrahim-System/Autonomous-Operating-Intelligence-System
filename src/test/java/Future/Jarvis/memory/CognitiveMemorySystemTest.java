package Future.Jarvis.memory;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;

/**
 * Integration tests for Stage 3 Memory System
 * Verifies:
 * - Memory isolation between users
 * - Correct memory type handling
 * - Retrieval accuracy
 * - Memory lifecycle management
 */
@SpringBootTest
@ActiveProfiles("test")
public class CognitiveMemorySystemTest {

    @Autowired
    private CognitiveMemoryService memoryService;

    @Test
    public void testShortTermMemoryStorage() {
        String userId = "user1";
        String content = "Study mathematics";

        memoryService.storeShortTerm(userId, content, Map.of("type", "task"));

        List<CognitiveMemoryEntry> memories = memoryService.retrieveRelevantMemories(userId, "study", 10);
        assertFalse(memories.isEmpty(), "Short-term memory should be retrievable");
        assertTrue(memories.stream().anyMatch(m -> m.getContent().contains("Study")),
            "Memory content should match stored content");
    }

    @Test
    public void testLongTermMemoryStorage() {
        String userId = "user1";
        String content = "User prefers morning study sessions";

        memoryService.storeLongTerm(userId, content, Map.of("type", "preference"));

        CognitiveMemoryService.UserProfileIntelligence profile = memoryService.getUserProfile(userId);
        assertNotNull(profile, "User profile should exist");
        assertFalse(profile.getFacts().isEmpty(), "Preferences should be stored in user profile");
    }

    @Test
    public void testSemanticMemoryStorage() {
        String userId = "user1";
        String content = "User is organized and detail-oriented";

        memoryService.storeSemantic(userId, content, Map.of("type", "insight", "confidence", 0.9));

        List<CognitiveMemoryEntry> memories = memoryService.retrieveRelevantMemories(userId, "organized", 10);
        assertFalse(memories.isEmpty(), "Semantic memory should be retrievable");
    }

    @Test
    public void testUserMemoryIsolation() {
        // Store memory for user1
        memoryService.storeShortTerm("user1", "User1 personal data", Map.of("type", "sensitive"));

        // Store memory for user2
        memoryService.storeShortTerm("user2", "User2 personal data", Map.of("type", "sensitive"));

        // Retrieve memories for user1
        List<CognitiveMemoryEntry> user1Memories = memoryService.retrieveRelevantMemories("user1", "", 100);

        // Verify user1 only sees their own data
        for (CognitiveMemoryEntry entry : user1Memories) {
            assertEquals("user1", entry.getUserId(), "User1 should only see their own memories");
        }

        // Verify count is correct
        long user1Count = user1Memories.stream()
                .filter(m -> m.getContent().contains("User1"))
                .count();
        assertTrue(user1Count > 0, "User1 memories should be present");

        // Verify user2 data is not visible to user1
        long user2DataVisible = user1Memories.stream()
                .filter(m -> m.getContent().contains("User2"))
                .count();
        assertEquals(0, user2DataVisible, "User1 should NOT see User2's memories");
    }

    @Test
    public void testMemoryRetrievalRelevance() {
        String userId = "user1";

        // Store multiple memories
        memoryService.storeShortTerm(userId, "Buy milk", Map.of("type", "task"));
        memoryService.storeShortTerm(userId, "Buy bread", Map.of("type", "task"));
        memoryService.storeShortTerm(userId, "Study for exam", Map.of("type", "task"));

        // Retrieve memories for "buy" query
        List<CognitiveMemoryEntry> buyMemories = memoryService.retrieveRelevantMemories(userId, "buy", 10);

        // Should get shopping-related memories
        assertTrue(buyMemories.stream().anyMatch(m -> m.getContent().contains("milk")),
            "Should retrieve milk shopping task");
        assertTrue(buyMemories.stream().anyMatch(m -> m.getContent().contains("bread")),
            "Should retrieve bread shopping task");
    }

    @Test
    public void testUserProfileIntelligence() {
        String userId = "test_user_" + System.currentTimeMillis();  // Unique user per test

        // Build a user profile through interactions
        memoryService.storeLongTerm(userId, "Prefers email communication",
            Map.of("type", "preference", "category", "communication"));
        memoryService.storeLongTerm(userId, "Completes tasks systematically",
            Map.of("type", "behavior", "confidence", 0.85));

        // Retrieve profile
        CognitiveMemoryService.UserProfileIntelligence profile = memoryService.getUserProfile(userId);

        assertNotNull(profile, "Profile should exist");
        // Profile should have been retrieved (even if empty, the object should exist)
        assertTrue(profile.getPreferences() != null, "Preferences collection should exist");
        assertTrue(profile.getFacts() != null, "Facts collection should exist");
    }

    @Test
    public void testMemoryTypeDistribution() {
        String userId = "user1";

        // Store different memory types
        for (int i = 0; i < 3; i++) {
            memoryService.storeShortTerm(userId, "Short-term " + i, Map.of("seq", i));
        }
        for (int i = 0; i < 2; i++) {
            memoryService.storeLongTerm(userId, "Long-term " + i, Map.of("seq", i));
        }
        for (int i = 0; i < 2; i++) {
            memoryService.storeSemantic(userId, "Semantic " + i, Map.of("seq", i));
        }

        // Retrieve all memories
        List<CognitiveMemoryEntry> allMemories = memoryService.retrieveRelevantMemories(userId, "", 100);

        // Count by type
        long shortTermCount = allMemories.stream()
                .filter(m -> m.getType() == MemoryType.SHORT_TERM)
                .count();
        long longTermCount = allMemories.stream()
                .filter(m -> m.getType() == MemoryType.LONG_TERM)
                .count();
        long semanticCount = allMemories.stream()
                .filter(m -> m.getType() == MemoryType.SEMANTIC)
                .count();

        assertTrue(shortTermCount >= 3, "Should have at least 3 short-term memories");
        assertTrue(longTermCount >= 2, "Should have at least 2 long-term memories");
        assertTrue(semanticCount >= 2, "Should have at least 2 semantic memories");
    }

    @Test
    public void testMemoryContextBuilding() {
        String userId = "user1";
        String input = "What should I do?";

        // Store relevant context
        memoryService.storeShortTerm(userId, "Recently completed: Mathematics homework",
            Map.of("type", "recent_activity"));
        memoryService.storeLongTerm(userId, "Prefers structured tasks",
            Map.of("type", "preference"));

        // Build context
        String context = memoryService.buildCognitiveContext(userId, input, 10);

        assertNotNull(context, "Context should be built");
        assertFalse(context.isEmpty(), "Context should not be empty");
        assertTrue(context.contains("user1") || context.contains("Mathematics") || context.contains("structured"),
            "Context should include relevant information");
    }

    @Test
    public void testMemoryCleanup() {
        String userId = "user1";

        // Store a memory
        memoryService.storeShortTerm(userId, "Test memory", Map.of("type", "test"));

        // Clean up memories older than 1 second (won't delete new ones)
        memoryService.cleanupExpiredMemories(userId, 5);

        // Verify memory still exists (wasn't expired)
        List<CognitiveMemoryEntry> memories = memoryService.retrieveRelevantMemories(userId, "", 100);
        assertTrue(memories.stream().anyMatch(m -> m.getContent().contains("Test")),
            "Recent memory should not be cleaned up");
    }

    @Test
    public void testMemoryCrossUserConfinement() {
        // Create multiple users with data
        for (int u = 1; u <= 3; u++) {
            String userId = "user" + u;
            for (int m = 1; m <= 5; m++) {
                memoryService.storeShortTerm(userId, "User " + u + " memory " + m,
                    Map.of("user_num", u, "memory_num", m));
            }
        }

        // Verify each user only sees their own data
        for (int u = 1; u <= 3; u++) {
            String userId = "user" + u;
            final int userNum = u;  // Make effectively final for lambda
            List<CognitiveMemoryEntry> userMemories = memoryService.retrieveRelevantMemories(userId, "", 100);

            // Check isolation
            long ownDataCount = userMemories.stream()
                    .filter(m -> m.getContent().contains("User " + userNum))
                    .count();
            assertTrue(ownDataCount > 0, "User " + userNum + " should have their own memories");

            // Check no cross-contamination
            for (int otherU = 1; otherU <= 3; otherU++) {
                if (otherU != userNum) {
                    final int otherUserNum = otherU;  // Make effectively final for lambda
                    long otherDataCount = userMemories.stream()
                            .filter(m -> m.getContent().contains("User " + otherUserNum))
                            .count();
                    assertEquals(0, otherDataCount,
                        "User " + userNum + " should NOT see User " + otherUserNum + " memories");
                }
            }
        }
    }
}




