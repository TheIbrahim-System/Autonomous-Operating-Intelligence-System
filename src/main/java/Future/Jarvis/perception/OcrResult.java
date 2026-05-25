package Future.Jarvis.perception;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * OCR Result - Structured output from optical character recognition
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OcrResult {
    private String extractedText;
    private Double confidence;
    private String layout; // JSON structure of text regions
    private Integer pageCount;
    private String detectedLanguage;
    private String sourceProvider; // tesseract, google-vision, openai, etc
    private String errorMessage;
    private Boolean isSuccessful;
    private String fileType; // pdf, image, screenshot, document
    private Integer textLineCount;
}

