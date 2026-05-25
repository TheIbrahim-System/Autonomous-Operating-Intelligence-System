package Future.Jarvis.memory;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.annotations.Type; // Hibernate specific annotation for JSON type
import org.hibernate.annotations.JdbcTypeCode; // For Hibernate 6+
import org.hibernate.type.SqlTypes; // For Hibernate 6+

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "memories", indexes = {
    @Index(name = "idx_memory_userId", columnList = "userId"),
    @Index(name = "idx_memory_userId_type", columnList = "userId, type")
})
@Getter
@Setter
@NoArgsConstructor // Required for JPA
@Slf4j
public class Memory {
    @Id
    private String id; // Store UUID as String in DB

    @Column(nullable = false)
    private String userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MemoryType type;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String content;

    @Column(nullable = false)
    private Instant createdAt;

    // For storing metadata as JSONB (PostgreSQL) or TEXT/JSON (MySQL)
    // Using @JdbcTypeCode for Hibernate 6+ to map JSON
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "json") // Use 'json' for MySQL 5.7+ or 'text' for older/generic
    private String metadataJson; // Store as String, convert to Map in getter/setter

    @Transient // Do not persist this field directly
    private Map<String, Object> metadata;

    // ObjectMapper for JSON conversion
    private static final ObjectMapper objectMapper = new ObjectMapper();

    // Constructor for new memories
    public Memory(String userId, MemoryType type, String content, Map<String, Object> metadata) {
        this.id = UUID.randomUUID().toString();
        this.userId = userId;
        this.type = type;
        this.content = content;
        this.createdAt = Instant.now();
        this.setMetadata(metadata); // Use setter to handle JSON conversion
    }

    // JPA PostLoad and PrePersist hooks for metadata conversion
    @PostLoad
    @PostPersist
    public void convertMetadataJsonToMap() {
        if (this.metadataJson != null && !this.metadataJson.isEmpty()) {
            try {
                this.metadata = objectMapper.readValue(this.metadataJson, Map.class);
            } catch (JsonProcessingException e) {
                log.error("Error converting metadata JSON to Map for memory {}: {}", this.id, e.getMessage());
                this.metadata = Map.of(); // Default to empty map on error
            }
        } else {
            this.metadata = Map.of();
        }
    }

    @PrePersist
    @PreUpdate
    public void convertMetadataMapToJson() {
        if (this.metadata != null && !this.metadata.isEmpty()) {
            try {
                this.metadataJson = objectMapper.writeValueAsString(this.metadata);
            } catch (JsonProcessingException e) {
                log.error("Error converting metadata Map to JSON for memory {}: {}", this.id, e.getMessage());
                this.metadataJson = "{}"; // Default to empty JSON on error
            }
        } else {
            this.metadataJson = null; // Store null if empty
        }
    }

    // Custom setter for metadata to ensure JSON conversion
    public void setMetadata(Map<String, Object> metadata) {
        this.metadata = metadata;
        convertMetadataMapToJson(); // Ensure metadataJson is updated
    }

    // Custom getter for metadata to ensure Map conversion
    public Map<String, Object> getMetadata() {
        if (this.metadata == null && this.metadataJson != null) {
            convertMetadataJsonToMap(); // Convert if not already converted
        }
        return this.metadata;
    }

    @Override
    public String toString() {
        return "Memory{" +
               "id='" + id + '\'' +
               ", userId='" + userId + '\'' +
               ", type=" + type +
               ", content='" + content + '\'' +
               ", createdAt=" + createdAt +
               ", metadata=" + metadata +
               '}';
    }
}
