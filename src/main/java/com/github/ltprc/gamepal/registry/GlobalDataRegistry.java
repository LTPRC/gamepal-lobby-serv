package com.github.ltprc.gamepal.registry;

import com.github.ltprc.gamepal.model.map.world.WorldInfo;
import com.github.ltprc.gamepal.model.message.Message;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-global game data registry.
 * Holds data that persists across worlds and is not tied to a single world instance.
 */
@Component
public class GlobalDataRegistry {

    private final Map<String, WorldInfo> worldInfoMap = new ConcurrentHashMap<>(); // worldId, worldInfo
    private final Map<String, String> userWorldMap = new ConcurrentHashMap<>(); // userCode, worldId
    private final Map<String, Set<String>> contactMap = new ConcurrentHashMap<>(); // userCode, contact
    private final Map<String, Queue<Message>> messageMap = new ConcurrentHashMap<>(); // userCode, message

    public Map<String, WorldInfo> getWorldInfoMap() {
        return worldInfoMap;
    }

    public Map<String, String> getUserWorldMap() {
        return userWorldMap;
    }

    public Map<String, Set<String>> getContactMap() {
        return contactMap;
    }

    public Map<String, Queue<Message>> getMessageMap() {
        return messageMap;
    }
}
