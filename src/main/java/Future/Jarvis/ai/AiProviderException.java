package Future.Jarvis.ai;

/**
 * Exception thrown when an AI provider fails to process a request.
 */
public class AiProviderException extends RuntimeException {

    private final AiProviderType providerType;

    public AiProviderException(String message) {
        super(message);
        this.providerType = null;
    }

    public AiProviderException(String message, Throwable cause) {
        super(message, cause);
        this.providerType = null;
    }

    public AiProviderException(AiProviderType providerType, String message) {
        super("[" + providerType + "] " + message);
        this.providerType = providerType;
    }

    public AiProviderException(AiProviderType providerType, String message, Throwable cause) {
        super("[" + providerType + "] " + message, cause);
        this.providerType = providerType;
    }

    public AiProviderType getProviderType() {
        return providerType;
    }
}

