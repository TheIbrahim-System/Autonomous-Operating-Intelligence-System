package Future.Jarvis.perception;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

/**
 * Visual Analysis Result - Structured output from vision processing
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class VisualAnalysisResult {
    private String description;
    private String detectedObjects; // Comma-separated objects found
    private String detectedText; // OCR results
    private String sceneType; // "indoor", "outdoor", "document", etc
    private Integer objectCount;
    private Double visualComplexity; // 0-1 rating
    private String dominantColors;
    private Map<String, Object> detectedEntities = new HashMap<>(); // faces, text regions, etc
    private String sourceProvider; // openai, google, claude, local-vision, etc
    private String errorMessage;
    private Boolean isSuccessful;
    private Double processingTimeSeconds;
}

