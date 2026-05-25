package Future.Jarvis.ai;

public interface AiProvider {
    AiProviderType type();
    boolean isEnabled();
    String ask(String prompt);
}
