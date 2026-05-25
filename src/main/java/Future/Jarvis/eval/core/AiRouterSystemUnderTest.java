package Future.Jarvis.eval.core;

import Future.Jarvis.ai.AiRouterService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * Production {@link SystemUnderTest} that routes through the real AI router.
 *
 * Used when the eval framework is invoked against the live system (e.g. for
 * scheduled regression runs). Tests prefer a stub implementation.
 */
@Component
@Primary
@ConditionalOnBean(AiRouterService.class)
@RequiredArgsConstructor
public class AiRouterSystemUnderTest implements SystemUnderTest {

    private final AiRouterService aiRouter;

    @Override
    public String ask(String prompt) {
        if (prompt == null || prompt.isBlank()) return "";
        try {
            return aiRouter.ask(prompt);
        } catch (Exception e) {
            return "";
        }
    }
}
