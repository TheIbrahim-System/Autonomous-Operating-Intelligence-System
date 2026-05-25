package Future.Jarvis.ai;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Centralized configuration for all AI providers.
 * Consolidates provider-specific settings for easier management and validation.
 */
@Component
@RequiredArgsConstructor
public class AiProviderConfig {

    @Value("${jarvis.ai.ollama.enabled:true}")
    private boolean ollamaEnabled;

    @Value("${jarvis.ai.ollama.base-url:http://localhost:11434}")
    private String ollamaBaseUrl;

    @Value("${jarvis.ai.ollama.model:llama3.2}")
    private String ollamaModel;

    @Value("${jarvis.ai.ollama.timeout-seconds:30}")
    private int ollamaTimeout;

    @Value("${jarvis.ai.groq.enabled:false}")
    private boolean groqEnabled;

    @Value("${jarvis.ai.groq.api-key:}")
    private String groqApiKey;

    @Value("${jarvis.ai.groq.model:llama-3.1-8b-instant}")
    private String groqModel;

    @Value("${jarvis.ai.groq.base-url:https://api.groq.com/openai/v1}")
    private String groqBaseUrl;

    @Value("${jarvis.ai.groq.timeout-seconds:30}")
    private int groqTimeout;

    @Value("${jarvis.ai.gemini.enabled:false}")
    private boolean geminiEnabled;

    @Value("${jarvis.ai.gemini.api-key:}")
    private String geminiApiKey;

    @Value("${jarvis.ai.gemini.model:gemini-1.5-flash}")
    private String geminiModel;

    @Value("${jarvis.ai.gemini.base-url:https://generativelanguage.googleapis.com}")
    private String geminiBaseUrl;

    @Value("${jarvis.ai.gemini.timeout-seconds:30}")
    private int geminiTimeout;

    @Value("${jarvis.ai.hugging-face.enabled:false}")
    private boolean huggingFaceEnabled;

    @Value("${jarvis.ai.hugging-face.api-key:}")
    private String huggingFaceApiKey;

    @Value("${jarvis.ai.hugging-face.model:mistralai/Mistral-7B-Instruct-v0.2}")
    private String huggingFaceModel;

    @Value("${jarvis.ai.hugging-face.base-url:https://api-inference.huggingface.co}")
    private String huggingFaceBaseUrl;

    @Value("${jarvis.ai.hugging-face.timeout-seconds:30}")
    private int huggingFaceTimeout;

    // Ollama getters
    public boolean isOllamaEnabled() { return ollamaEnabled; }
    public String getOllamaBaseUrl() { return ollamaBaseUrl; }
    public String getOllamaModel() { return ollamaModel; }
    public int getOllamaTimeout() { return ollamaTimeout; }

    // Groq getters
    public boolean isGroqEnabled() { return groqEnabled; }
    public String getGroqApiKey() { return groqApiKey; }
    public String getGroqModel() { return groqModel; }
    public String getGroqBaseUrl() { return groqBaseUrl; }
    public int getGroqTimeout() { return groqTimeout; }

    // Gemini getters
    public boolean isGeminiEnabled() { return geminiEnabled; }
    public String getGeminiApiKey() { return geminiApiKey; }
    public String getGeminiModel() { return geminiModel; }
    public String getGeminiBaseUrl() { return geminiBaseUrl; }
    public int getGeminiTimeout() { return geminiTimeout; }

    // HuggingFace getters
    public boolean isHuggingFaceEnabled() { return huggingFaceEnabled; }
    public String getHuggingFaceApiKey() { return huggingFaceApiKey; }
    public String getHuggingFaceModel() { return huggingFaceModel; }
    public String getHuggingFaceBaseUrl() { return huggingFaceBaseUrl; }
    public int getHuggingFaceTimeout() { return huggingFaceTimeout; }
}

