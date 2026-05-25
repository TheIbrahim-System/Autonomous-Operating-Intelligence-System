package Future.Jarvis.services;

import Future.Jarvis.ai.AiRouterService;
import Future.Jarvis.ai.StructuredAiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * AI service that:
 * - Builds prompts with context
 * - Enforces structured response format
 * - Handles AI response parsing
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiService {
    private final AiRouterService aiRouterService;

    /**
     * Asks the AI to process user input with context.
     * Returns a structured response parsed from the raw AI output.
     */
    public StructuredAiResponse askAI(String input, String memoryContext) {
        // Build a prompt that encourages structured JSON output
        String prompt = buildPrompt(input, memoryContext);

        try {
            log.debug("Sending prompt to AI router (length: {})", prompt.length());
            String rawResponse = aiRouterService.ask(prompt);
            log.debug("Received raw response from AI (length: {})", rawResponse.length());

            // Parse the raw response into a structured format
            StructuredAiResponse structured = StructuredAiResponse.fromJson(rawResponse);

            if (!structured.isValid()) {
                log.warn("AI response validation failed, returning UNKNOWN action");
                return StructuredAiResponse.unknown("Invalid action in response");
            }

            log.info("Successfully parsed AI response with action: {}", structured.action());
            return structured;

        } catch (Exception ex) {
            log.error("Error processing AI response: {}", ex.getMessage(), ex);
            return StructuredAiResponse.unknown("Failed to process AI response: " + ex.getMessage());
        }
    }

    /**
     * Builds a carefully crafted prompt that encourages structured JSON output.
     * Uses explicit instructions and examples.
     */
    private String buildPrompt(String input, String memoryContext) {
        return """
                You are the JARVIS Stage 2 intelligent agent planner.
                
                CRITICAL: You MUST respond with ONLY a valid JSON object on a single line.
                No explanations, no markdown, no extra text.
                
                Allowed actions:
                - CREATE_TASK (requires title field)
                - SHOW_TASKS
                - UNKNOWN (if input is unclear)
                
                Response MUST be valid JSON with this structure:
                {"action":"ACTION_NAME","title":"optional title for CREATE_TASK"}
                
                Examples:
                {"action":"CREATE_TASK","title":"buy milk"}
                {"action":"SHOW_TASKS"}
                {"action":"UNKNOWN"}
                
                Recent conversation context:
                %s
                
                User input:
                %s
                
                Respond now with ONLY the JSON object:""".formatted(memoryContext, input);
    }
}
