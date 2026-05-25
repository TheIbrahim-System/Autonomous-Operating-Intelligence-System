package Future.Jarvis.agents.framework.communication;

import lombok.*;

import java.util.*;

/**
 * Agent Message
 * Structured message for inter-agent communication
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AgentMessage {

    private String messageId;
    private String senderId;
    private String recipientId;
    private String messageType;
    private Map<String, Object> payload;
    private Long timestamp;
    private Integer priority;
    private Boolean requiresAck;
    private String correlationId;
    private Map<String, Object> metadata;

    public enum MessageType {
        REQUEST,
        RESPONSE,
        DELEGATION,
        NEGOTIATION,
        BROADCAST,
        ESCALATION,
        QUERY,
        COMMAND,
        REPORT,
        ACKNOWLEDGMENT
    }
}
