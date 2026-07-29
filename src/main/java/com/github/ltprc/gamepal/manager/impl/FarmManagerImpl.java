package com.github.ltprc.gamepal.manager.impl;

import com.github.ltprc.gamepal.config.BlockConstants;
import com.github.ltprc.gamepal.config.ItemConstants;
import com.github.ltprc.gamepal.factory.BlockFactory;
import com.github.ltprc.gamepal.manager.FarmManager;
import com.github.ltprc.gamepal.manager.ItemManager;
import com.github.ltprc.gamepal.model.map.FarmInfo;
import com.github.ltprc.gamepal.model.map.block.Block;
import com.github.ltprc.gamepal.model.map.block.MovementInfo;
import com.github.ltprc.gamepal.model.map.world.GameWorld;
import com.github.ltprc.gamepal.service.PlayerService;
import com.github.ltprc.gamepal.util.BlockUtil;
import com.github.ltprc.gamepal.util.ErrorUtil;
import com.github.ltprc.gamepal.registry.WorldDataRegistry;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class FarmManagerImpl implements FarmManager {

    private static final Log logger = LogFactory.getLog(FarmManagerImpl.class);

    @Autowired
    private PlayerService playerService;

    @Autowired
    private ItemManager itemManager;

    @Autowired
    private WorldDataRegistry worldDataRegistry;

    @Override
    public void updateFarmStatus(GameWorld world) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());
        worldData.getFarmMap().values().forEach(farm -> {
            if (farm.getCropStatus() == BlockConstants.CROP_STATUS_PLANTED) {
                farm.setCropFrame(farm.getCropFrame() + 1);
                if (farm.getCropFrame() >= BlockConstants.CROP_PERIOD) {
                    farm.setCropStatus(BlockConstants.CROP_STATUS_MATURE);
                    farm.setCropFrame(0);
                }
            }
        });
    }

    @Override
    public void plant(GameWorld world, String userCode, String farmId, String cropCode) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());
        if (!worldData.getPlayerInfoMap().containsKey(userCode) || !worldData.getFarmMap().containsKey(farmId)) {
            logger.error(ErrorUtil.ERROR_1007);
            return;
        }
        FarmInfo farmInfo = worldData.getFarmMap().get(farmId);
        if (farmInfo.getCropStatus() != BlockConstants.CROP_STATUS_NONE
                && farmInfo.getCropStatus() != BlockConstants.CROP_STATUS_GATHERED) {
            logger.error(ErrorUtil.ERROR_1014);
            return;
        }
        if (!worldData.getBagInfoMap().containsKey(userCode)
                || !worldData.getBagInfoMap().get(userCode).getItems().containsKey(cropCode)
                || worldData.getBagInfoMap().get(userCode).getItems().get(cropCode) < 1) {
            logger.error(ErrorUtil.ERROR_1035);
            return;
        }
        if (!ItemConstants.ITEM_PLANT_MAP.containsKey(cropCode)) {
            logger.error(ErrorUtil.ERROR_1042);
            return;
        }
        playerService.generateNotificationMessage(userCode, "种植成功。");
        itemManager.getItem(world, userCode, cropCode, -1, true);
        farmInfo.setCropStatus(BlockConstants.CROP_STATUS_PLANTED);
        farmInfo.setCropAmount(ThreadLocalRandom.current().nextInt(3) + 3);
        farmInfo.setCropCode(ItemConstants.ITEM_PLANT_MAP.get(cropCode));
    }

    @Override
    public void gather(GameWorld world, String userCode, String farmId) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());
        if (!worldData.getPlayerInfoMap().containsKey(userCode) || !worldData.getFarmMap().containsKey(farmId)) {
            logger.error(ErrorUtil.ERROR_1007);
            return;
        }
        FarmInfo farmInfo = worldData.getFarmMap().get(farmId);
        if (farmInfo.getCropStatus() != BlockConstants.CROP_STATUS_MATURE) {
            logger.error(ErrorUtil.ERROR_1014);
            return;
        }
        playerService.generateNotificationMessage(userCode, "采集成功。");
        itemManager.getItem(world, userCode, farmInfo.getCropCode(), farmInfo.getCropAmount(), true);
        farmInfo.setCropStatus(BlockConstants.CROP_STATUS_GATHERED);
        farmInfo.setCropAmount(0);
    }

    @Override
    public Optional<Block> generateCropByFarm(GameWorld world, Block farmBlock) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());
        String farmId = farmBlock.getBlockInfo().getId();
        if (!worldData.getFarmMap().containsKey(farmId)) {
            logger.error(ErrorUtil.ERROR_1007);
            return Optional.empty();
        }
        FarmInfo farmInfo = worldData.getFarmMap().get(farmId);
        Integer cropCode = null;
        if (farmInfo.getCropStatus() == BlockConstants.CROP_STATUS_PLANTED) {
            cropCode = farmInfo.getCropFrame() * 2 < BlockConstants.CROP_PERIOD
                    ? BlockConstants.BLOCK_CODE_CROP_1
                    : BlockConstants.BLOCK_CODE_CROP_2;
        } else if (farmInfo.getCropStatus() == BlockConstants.CROP_STATUS_MATURE) {
            cropCode = BlockConstants.BLOCK_CODE_CROP_3;
        } else if (farmInfo.getCropStatus() == BlockConstants.CROP_STATUS_GATHERED) {
            cropCode = BlockConstants.BLOCK_CODE_CROP_0;
        }
        return null != cropCode ? Optional.of(new Block(farmBlock.getWorldCoordinate(),
                BlockFactory.createBlockInfoByCode(cropCode),
                new MovementInfo()))
                : Optional.empty();
    }
}
