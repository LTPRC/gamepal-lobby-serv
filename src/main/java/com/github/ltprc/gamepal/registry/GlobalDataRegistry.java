package com.github.ltprc.gamepal.registry;

import com.github.ltprc.gamepal.model.map.world.GameWorld;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListSet;

/**
 * Server-global game data registry.
 * Holds data that persists across worlds and is not tied to a single world instance.
 */
@Component
public class GlobalDataRegistry {

    private final Map<String, GameWorld> worldMap = new ConcurrentHashMap<>(); // worldId, world
    private final Map<String, String> userWorldMap = new ConcurrentHashMap<>(); // userCode, worldId
    private final Map<String, Set<String>> contactMap = new ConcurrentHashMap<>(); // userCode, contacts

    public Map<String, GameWorld> getWorldMap() {
        return worldMap;
    }

    public Map<String, String> getUserWorldMap() {
        return userWorldMap;
    }

    public Map<String, Set<String>> getContactMap() {
        return contactMap;
    }
}
