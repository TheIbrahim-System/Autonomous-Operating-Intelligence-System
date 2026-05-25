package Future.Jarvis.dtos;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
@JsonInclude(JsonInclude.Include.NON_NULL) // Exclude null fields from JSON output
public record AppEventDTO(
        String id,
        String type, // e.g., "COGNITION_EVENT", "MEMORY_EVENT", "ORCHESTRATION_EVENT"
        String timestamp, // ISO 8601 string
        String source, // e.g., "cognition-engine", "memory-service"
        String correlationId, // For tracing related events across systems
        String userId,
        Object payload // Generic payload for the specific event data
) {
    public AppEventDTO {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
        if (timestamp == null) {
            timestamp = Instant.now().toString();
        }
    }
}
