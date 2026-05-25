package Future.Jarvis.perception;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Speech Recognition Result - Structured output from STT processing
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SpeechRecognitionResult {
    private String transcription;
    private Double confidence;
    private String language;
    private Integer audioLengthMillis;
    private Boolean isFinal;
    private String sourceProvider; // whisper, deepgram, google, etc
    private String errorMessage;
    private Boolean isSuccessful;
    private Integer wordCount;
}

