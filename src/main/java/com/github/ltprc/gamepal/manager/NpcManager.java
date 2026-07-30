package com.github.ltprc.gamepal.manager;


import com.alibaba.fastjson.JSONObject;
import com.github.ltprc.gamepal.model.map.block.Block;
import com.github.ltprc.gamepal.model.map.coordinate.WorldCoordinate;

import java.math.BigDecimal;

public interface NpcManager {

    Block createCreature(String worldId, final int playerType, final int creatureType, String blockId);

    Block putCreature(String worldId, final String blockId, final WorldCoordinate worldCoordinate);

    JSONObject changeNpcBehavior(String worldId, JSONObject request);

    Block putSpecificCreature(String worldId, final String blockId, final WorldCoordinate worldCoordinate,
                              final BigDecimal distance, final int playerType, final int creatureType,
                              final int behavior, final int stance, final boolean[] exemption);

    Block putSpecificCreatureByRole(String worldId, final String blockId, final WorldCoordinate worldCoordinate,
                                    final int role);

    void updateNpcBrains(String worldId);

    boolean prepare2Attack(String worldId, final String fromBlockId, final String toBlockId);

    void resetNpcBrainQueues(String worldId, String npcBlockId);
}
