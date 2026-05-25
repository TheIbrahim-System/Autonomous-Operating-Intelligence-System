package Future.Jarvis.world.model;

import java.util.List;

public record CausalChain(
        String chainId,
        String context,
        List<CausalLink> links,
        String summary,
        double confidence
) {}
