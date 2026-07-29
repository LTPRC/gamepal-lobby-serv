package com.github.ltprc.gamepal.registry;

import org.springframework.stereotype.Component;

import javax.websocket.Session;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-global infrastructure registry for connection-related state.
 */
@Component
public class ConnectionRegistry {

    private final Map<String, Session> sessionMap = new ConcurrentHashMap<>(); // userCode, session
    private final Map<String, String> tokenMap = new ConcurrentHashMap<>(); // userCode, token

    public Map<String, Session> getSessionMap() {
        return sessionMap;
    }

    public Map<String, String> getTokenMap() {
        return tokenMap;
    }
}
