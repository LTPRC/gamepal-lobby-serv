package com.github.ltprc.gamepal.manager;

import com.github.ltprc.gamepal.model.map.block.Block;

public interface InteractionManager {
    void focusOnBlock(String worldId, String blockId, Block block);
    void interactBlocks(String worldId, String blockId, int interactionCode);
}
