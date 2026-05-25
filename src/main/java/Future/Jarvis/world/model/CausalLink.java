package Future.Jarvis.world.model;

public record CausalLink(
        String cause,
        String effect,
        double confidence,
        String explanation
) {}
