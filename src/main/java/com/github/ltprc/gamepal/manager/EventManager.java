package com.github.ltprc.gamepal.manager;

import com.github.ltprc.gamepal.model.map.coordinate.WorldCoordinate;
import com.github.ltprc.gamepal.model.map.block.Block;

public interface EventManager {
    void addEvent(String worldId, int eventCode, String sourceId, WorldCoordinate worldCoordinate);
    void updateEvent(String worldId, Block eventBlock, long timestamp);
    void affectBlock(String worldId, Block eventBlock, Block targetBlock);
    void changeHp(String worldId, Block block, int value, boolean isAbsolute);
}
