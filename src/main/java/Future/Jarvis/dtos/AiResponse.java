package Future.Jarvis.dtos;

public class AiResponse {
    private String action;
    private String title;

    public AiResponse() {
    }

    public AiResponse(String action, String title) {
        this.action = action;
        this.title = title;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }
}
