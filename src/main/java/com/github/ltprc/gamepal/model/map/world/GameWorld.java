package com.github.ltprc.gamepal.model.map.world;

import com.github.ltprc.gamepal.model.creature.ControlInfo;
import com.github.ltprc.gamepal.model.map.FarmInfo;
import com.github.ltprc.gamepal.model.message.Message;
import com.github.ltprc.gamepal.model.creature.BagInfo;
import com.github.ltprc.gamepal.model.creature.PlayerInfo;
import com.github.ltprc.gamepal.model.game.Game;
import com.github.ltprc.gamepal.model.creature.InteractionInfo;
import com.github.ltprc.gamepal.model.map.region.Region;
import com.github.ltprc.gamepal.model.creature.NpcBrain;
import com.github.ltprc.gamepal.model.map.coordinate.WorldCoordinate;
import com.github.ltprc.gamepal.model.map.block.Block;
import com.github.ltprc.gamepal.terminal.Terminal;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.websocket.Session;
import java.util.Map;
import java.util.Queue;


@EqualsAndHashCode(callSuper = true)
@Data
public class GameWorld extends GameWorldInfo {
    private Map<Integer, Region> regionMap; // regionNo, region
    private Map<Integer, Game> gameMap; // gameNo, game
    private Map<String, Terminal> terminalMap; // interactionId, terminal

    // Common player info maps
    private Map<String, PlayerInfo> playerInfoMap;
    private Map<String, boolean[]> flagMap; // userCode, token
    private Map<String, NpcBrain> npcBrainMap; // userCode, npcBrain

    // Human-player info maps
    private Map<String, Session> sessionMap; // userCode, session
    private Map<String, String> tokenMap; // userCode, token
    private Map<String, Long> onlineMap; // userCode, timestamp
    private Map<String, Queue<Message>> messageMap; // userCode, message queue
    private Map<String, Map<String, Long>> playerBlockMap; // userCode, blockId, timeUpdated
    private Map<String, InteractionInfo> interactionInfoMap;
    private Map<String, Map<String, Integer>> relationMap;
    private Map<String, ControlInfo> controlInfoMap;

    // Special block info maps
    private Map<String, Block> blockMap; // id, non-creature block
    private Map<String, String> sourceMap; // id, sourceId
    private Map<String, Block> creatureMap; // code, creature block
    private Map<String, BagInfo> bagInfoMap;
    private Map<String, BagInfo> preservedBagInfoMap;
    private Map<String, Map.Entry<String, Integer>> dropMap;
    private Map<String, WorldCoordinate> teleportMap;
    private Map<String, FarmInfo> farmMap;
    private Map<String, String> textDisplayMap;
}
