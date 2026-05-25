package Future.Jarvis.agents.framework;

import Future.Jarvis.agents.framework.communication.AgentMessage;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Agent Message Handler Interface
 * Defines how agents process different message types
 */
@FunctionalInterface
public interface AgentMessageHandler {
    void handle(AgentMessage message) throws Exception;
}

