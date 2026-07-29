package com.github.ltprc.gamepal.manager;

import com.github.ltprc.gamepal.model.map.coordinate.Coordinate;
import com.github.ltprc.gamepal.model.map.block.Block;
import com.github.ltprc.gamepal.model.map.coordinate.PlanarCoordinate;
import com.github.ltprc.gamepal.model.map.coordinate.WorldCoordinate;

import java.math.BigDecimal;

public interface MovementManager {
    void settleCreatureAcceleration(String worldId, Block block, PlanarCoordinate accelerationCoordinate, int movementMode);
    void settleGravityAcceleration(String worldId, Block block);
    void settleAcceleration(String worldId, Block block, Coordinate acceleration, BigDecimal maxPlanarSpeed,
                            BigDecimal maxVerticalSpeed);
    void settleSpeed(String worldId, Block worldMovingBlock);
    void settleCoordinate(String worldId, Block block, final WorldCoordinate newWorldCoordinate, boolean isTeleport);
    void syncFloorCode(String worldId, Block block);
    void updateCreatureMaxSpeed(String worldId, String userCode);
    boolean detectCollision(String worldId, Block block1, Block block2, boolean relocate);
    boolean detectLinearCollision(String worldId, WorldCoordinate from, Block block1, Block block2, boolean relocate);
    boolean detectSectorInfluence(String worldId, WorldCoordinate from, Block block1, Block block2,
                                  BigDecimal sectorAngle);
    boolean detectCylinderInfluence(String worldId, WorldCoordinate from, Block block1, Block block2,
                                    BigDecimal planarDistance, BigDecimal verticalDistance);
}
