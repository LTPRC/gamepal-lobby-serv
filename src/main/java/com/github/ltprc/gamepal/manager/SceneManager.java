package com.github.ltprc.gamepal.manager;

import com.alibaba.fastjson.JSONObject;
import com.github.ltprc.gamepal.model.map.block.StructuredBlock;
import com.github.ltprc.gamepal.model.map.coordinate.IntegerCoordinate;
import com.github.ltprc.gamepal.model.map.region.Region;
import com.github.ltprc.gamepal.model.map.coordinate.WorldCoordinate;
import com.github.ltprc.gamepal.model.map.block.Block;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;

public interface SceneManager {
    void fillScene(final String worldId, final Region region, final IntegerCoordinate sceneCoordinate);
    Queue<StructuredBlock> collectSurroundingBlocks(final String worldId, final Block player,
                                                    final int sceneScanRadius, final boolean usePerception);
    Queue<StructuredBlock> collectSurroundingBlocksFromScenes(final String worldId, final Block player,
                                                              final int sceneScanRadius);
    Queue<StructuredBlock> collectSurroundingBlocksFromCreatureMap(final String worldId, final Block player,
                                                                   final int sceneScanRadius,
                                                                   final boolean usePerception);
    List<Block> collideBlocks(final String worldId, WorldCoordinate fromWorldCoordinate, Block eventBlock,
                              boolean relocate);
    List<Block> collectBlocks(final String worldId, WorldCoordinate fromWorldCoordinate, Block eventBlock);
    int[][] collectGridsByBlockId(final String worldId, final String blockId, final int sceneScanRadius);
    BigDecimal[][] collectAltitudesByBlockId(final String worldId, final String blockId, final int sceneScanRadius);
    JSONObject convertBlock2OldBlockInstance(final String worldId, final String blockId, final Block block,
                                             final boolean useWorldCoordinate, final long timestamp);
    Block addDropBlock(final String worldId, final WorldCoordinate worldCoordinate,
                       final Map.Entry<String, Integer> drop);
    Block addTeleportBlock(final String worldId, final WorldCoordinate worldCoordinate, final int blockCode,
                           final WorldCoordinate to);
    Block addTextDisplayBlock(final String worldId, final WorldCoordinate worldCoordinate, final int blockCode,
                              final String textDisplay);
    Block addOtherBlock(final String worldId, final WorldCoordinate worldCoordinate, final int blockCode);
    boolean checkBlockSpace2Build(final String worldId, final Block block);
    void removeBlock(String worldId, Block block, boolean isDestroyed);
    int getGridBlockCode(final String worldId, final WorldCoordinate worldCoordinate);
    void setGridBlockCode(final String worldId, final WorldCoordinate worldCoordinate, final int code);
    BigDecimal getAltitude(final String worldId, final WorldCoordinate worldCoordinate, boolean checkGravitatedStack);
    void updateBlockAltitude(final String worldId, Block block);
    Optional<Block> queryGravitatedStackByWorldCoordinate(final String worldId, final WorldCoordinate worldCoordinate);
}
