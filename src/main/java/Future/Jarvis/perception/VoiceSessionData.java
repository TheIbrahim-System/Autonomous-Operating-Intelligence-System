package Future.Jarvis.perception;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Voice Session Data - Represents an active or completed voice interaction
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class VoiceSessionData {
    private String sessionId;
    private String userId;
    private String rawTranscription;
    private String cleanedTranscription;
    private Double confidence;
    private String language;
    private Integer durationMillis;
    private String detectedEmotion; // happy, sad, neutral, angry, etc
    private Double energyLevel; // 0-1 indicating voice intensity
    private Integer estimatedWordCount;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Boolean isComplete;
    private String sourceDevice;
    private String rawAudioPath; // Path to stored audio file
    private Boolean isInterrupted;
}

