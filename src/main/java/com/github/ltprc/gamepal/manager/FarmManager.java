package com.github.ltprc.gamepal.manager;

import com.github.ltprc.gamepal.model.map.block.Block;

import java.util.Optional;

public interface FarmManager {

    void updateFarmStatus(String worldId);

    void plant(String worldId, String userCode, String farmId, String corpCode);

    void gather(String worldId, String userCode, String farmId);

    Optional<Block> generateCropByFarm(String worldId, Block farmBlock);
}
