package Future.Jarvis.cognition;

import Future.Jarvis.entities.CognitiveEvent;
import Future.Jarvis.repositories.CognitiveEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CognitiveEventBusTest {

    @Mock
    private CognitiveEventRepository eventRepository;

    @Mock
    private CognitiveObservabilityService observabilityService;

    @Test
    void averageProcessingTimeUsesDurationAcrossMinuteBoundaries() {
        Long userId = 991L;
        LocalDateTime createdAt = LocalDateTime.of(2026, 5, 23, 16, 0, 50);
        LocalDateTime processedAt = LocalDateTime.of(2026, 5, 23, 16, 1, 10);

        CognitiveEvent event = CognitiveEvent.builder()
                .id(10L)
                .userId(userId)
                .eventType(CognitiveEvent.EventType.SYSTEM_EVENT)
                .eventName("timing-check")
                .sourceEntity("test")
                .createdAt(createdAt)
                .processed(true)
                .processedAt(processedAt)
                .build();

        when(eventRepository.findByUserIdOrderByCreatedAtDesc(userId)).thenReturn(List.of(event));
        when(eventRepository.countByUserIdAndProcessedFalse(userId)).thenReturn(0L);

        CognitiveEventBus bus = new CognitiveEventBus(eventRepository, observabilityService);
        var stats = bus.getEventStatistics(userId);

        assertTrue(stats.containsKey("averageProcessingTimeSeconds"));
        assertEquals(20.0, (double) stats.get("averageProcessingTimeSeconds"), 0.001);
    }
}
