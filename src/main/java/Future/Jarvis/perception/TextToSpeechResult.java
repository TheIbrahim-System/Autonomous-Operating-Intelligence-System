package Future.Jarvis.perception;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Text-to-Speech Result - Structured output from TTS processing
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TextToSpeechResult {
    private byte[] audioData;
    private String audioFormat; // mp3, wav, ogg, etc
    private Integer durationMillis;
    private String voice; // voice identifier used
    private Double speed; // 0.5 to 2.0
    private String sourceProvider; // elevenlabs, google, coqui, etc
    private String errorMessage;
    private Boolean isSuccessful;
    private String audioUrl; // URL for streaming if applicable
}

