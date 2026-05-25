package Future.Jarvis.metacognition.model;

public record RecoveryAction(
        String actionType,
        String severity,
        String description,
        boolean humanConfirmationRequired
) {}
