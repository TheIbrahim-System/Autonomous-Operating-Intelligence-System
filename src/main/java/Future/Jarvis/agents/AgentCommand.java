package Future.Jarvis.agents;

public record AgentCommand(
        AgentAction action,
        String title
) {
    public static AgentCommand unknown() {
        return new AgentCommand(AgentAction.UNKNOWN, null);
    }
}
