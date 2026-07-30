package com.github.ltprc.gamepal.registry;

import com.github.ltprc.gamepal.model.creature.BagInfo;
import com.github.ltprc.gamepal.model.creature.ControlInfo;
import com.github.ltprc.gamepal.model.creature.InteractionInfo;
import com.github.ltprc.gamepal.model.creature.NpcBrain;
import com.github.ltprc.gamepal.model.creature.PlayerInfo;
import com.github.ltprc.gamepal.model.game.Game;
import com.github.ltprc.gamepal.model.map.FarmInfo;
import com.github.ltprc.gamepal.model.map.block.Block;
import com.github.ltprc.gamepal.model.map.coordinate.WorldCoordinate;
import com.github.ltprc.gamepal.model.map.region.Region;
import com.github.ltprc.gamepal.model.message.Message;
import com.github.ltprc.gamepal.terminal.Terminal;
import org.springframework.stereotype.Component;

import javax.websocket.Session;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListMap;

/**
 * Server-global singleton managing per-world runtime data.
 * Each world's data is encapsulated in a {@link WorldData} instance, keyed by worldId.
 */
@Component
public class WorldDataRegistry {

    private final Map<String, WorldData> worlds = new ConcurrentHashMap<>();

    /**
     * Get or create the WorldData for the given worldId.
     */
    public WorldData getWorldData(String worldId) {
        return worlds.computeIfAbsent(worldId, id -> new WorldData());
    }

    /**
     * Remove all data for the given worldId.
     */
    public void removeWorldData(String worldId) {
        worlds.remove(worldId);
    }

    /**
     * Get all world data entries.
     */
    public Map<String, WorldData> getWorlds() {
        return worlds;
    }

    /**
     * Per-world runtime data container.
     * Holds all runtime maps scoped to a single game world.
     */
    public static class WorldData {

        // Region / world structure
        private final Map<Integer, Region> regionMap = new ConcurrentHashMap<>();

        // Game
        private final Map<Integer, Game> gameMap = new ConcurrentHashMap<>();

        // Terminal
        private final Map<String, Terminal> terminalMap = new ConcurrentHashMap<>();

        // Common player info
        private final Map<String, PlayerInfo> playerInfoMap = new ConcurrentHashMap<>();
        private final Map<String, boolean[]> flagMap = new ConcurrentHashMap<>();
        private final Map<String, NpcBrain> npcBrainMap = new ConcurrentHashMap<>();

        // Online / message / interaction
        private final Map<String, Long> onlineMap = new ConcurrentHashMap<>();
        private final Map<String, Queue<Message>> messageMap = new ConcurrentHashMap<>();
        private final Map<String, Map<String, Long>> playerBlockMap = new ConcurrentHashMap<>();
        private final Map<String, InteractionInfo> interactionInfoMap = new ConcurrentHashMap<>();
        private final Map<String, Map<String, Integer>> relationMap = new ConcurrentHashMap<>();
        private final Map<String, ControlInfo> controlInfoMap = new ConcurrentHashMap<>();

        // Session / token
        private final Map<String, Session> sessionMap = new ConcurrentHashMap<>();
        private final Map<String, String> tokenMap = new ConcurrentHashMap<>();

        // Block maps
        private final Map<String, Block> blockMap = new ConcurrentSkipListMap<>();
        private final Map<String, String> sourceMap = new ConcurrentHashMap<>();
        private final Map<String, Block> creatureMap = new ConcurrentHashMap<>();
        private final Map<String, String> userCodeToBlockId = new ConcurrentHashMap<>();
        private final Map<String, BagInfo> bagInfoMap = new ConcurrentHashMap<>();
        private final Map<String, BagInfo> preservedBagInfoMap = new ConcurrentHashMap<>();
        private final Map<String, Map.Entry<String, Integer>> dropMap = new ConcurrentHashMap<>();
        private final Map<String, WorldCoordinate> teleportMap = new ConcurrentHashMap<>();
        private final Map<String, FarmInfo> farmMap = new ConcurrentHashMap<>();
        private final Map<String, String> textDisplayMap = new ConcurrentHashMap<>();

        // --- Region ---
        public Map<Integer, Region> getRegionMap() { return regionMap; }

        // --- Game ---
        public Map<Integer, Game> getGameMap() { return gameMap; }

        // --- Terminal ---
        public Map<String, Terminal> getTerminalMap() { return terminalMap; }

        // --- Player info ---
        public Map<String, PlayerInfo> getPlayerInfoMap() { return playerInfoMap; }
        public Map<String, boolean[]> getFlagMap() { return flagMap; }
        public Map<String, NpcBrain> getNpcBrainMap() { return npcBrainMap; }

        // --- Online / message / interaction ---
        public Map<String, Long> getOnlineMap() { return onlineMap; }
        public Map<String, Queue<Message>> getMessageMap() { return messageMap; }
        public Map<String, Map<String, Long>> getPlayerBlockMap() { return playerBlockMap; }
        public Map<String, InteractionInfo> getInteractionInfoMap() { return interactionInfoMap; }
        public Map<String, Map<String, Integer>> getRelationMap() { return relationMap; }
        public Map<String, ControlInfo> getControlInfoMap() { return controlInfoMap; }

        // --- Session / token ---
        public Map<String, Session> getSessionMap() { return sessionMap; }
        public Map<String, String> getTokenMap() { return tokenMap; }

        // --- Block maps ---
        public Map<String, Block> getBlockMap() { return blockMap; }
        public Map<String, String> getSourceMap() { return sourceMap; }
        public Map<String, Block> getCreatureMap() { return creatureMap; }
        public Map<String, String> getUserCodeToBlockId() { return userCodeToBlockId; }
        public Map<String, BagInfo> getBagInfoMap() { return bagInfoMap; }
        public Map<String, BagInfo> getPreservedBagInfoMap() { return preservedBagInfoMap; }
        public Map<String, Map.Entry<String, Integer>> getDropMap() { return dropMap; }
        public Map<String, WorldCoordinate> getTeleportMap() { return teleportMap; }
        public Map<String, FarmInfo> getFarmMap() { return farmMap; }
        public Map<String, String> getTextDisplayMap() { return textDisplayMap; }
    }
}
