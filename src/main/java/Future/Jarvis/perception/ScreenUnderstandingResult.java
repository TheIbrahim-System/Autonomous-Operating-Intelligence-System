package Future.Jarvis.perception;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

/**
 * Screen Understanding Result - Structured output from screen analysis
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ScreenUnderstandingResult {
    private String activeApplication;
    private String screenTitle;
    private String screenContent; // OCR of visible text
    private String uiElements; // JSON: detected buttons, inputs, menus
    private String detectedWorkflow; // What is user currently doing?
    private String suggestedNextSteps;
    private Boolean hasDocumentOpen;
    private String documentType; // code, spreadsheet, document, email, etc
    private Map<String, Object> interactiveElements = new HashMap<>();
    private String errorMessage;
    private Boolean isSuccessful;
    private Integer screenWidth;
    private Integer screenHeight;
}

