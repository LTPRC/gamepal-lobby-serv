package com.github.ltprc.gamepal.manager.impl;

import com.github.ltprc.gamepal.config.BlockConstants;
import com.github.ltprc.gamepal.config.CreatureConstants;
import com.github.ltprc.gamepal.config.GamePalConstants;
import com.github.ltprc.gamepal.config.MovementConstants;
import com.github.ltprc.gamepal.config.SkillConstants;
import com.github.ltprc.gamepal.manager.CharacterManager;
import com.github.ltprc.gamepal.manager.EventManager;
import com.github.ltprc.gamepal.manager.RelationManager;
import com.github.ltprc.gamepal.model.creature.BagInfo;
import com.github.ltprc.gamepal.model.creature.NpcBrain;
import com.github.ltprc.gamepal.model.creature.PlayerInfo;
import com.github.ltprc.gamepal.model.creature.Skill;
import com.github.ltprc.gamepal.model.item.Tool;
import com.github.ltprc.gamepal.model.map.block.Block;
import com.github.ltprc.gamepal.registry.StaticDataRegistry;
import com.github.ltprc.gamepal.registry.WorldDataRegistry;
import com.github.ltprc.gamepal.service.UserService;
import com.github.ltprc.gamepal.service.WorldService;
import com.github.ltprc.gamepal.util.SkillUtil;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

@Component
public class CharacterManagerImpl implements CharacterManager {

    private static final Log logger = LogFactory.getLog(CharacterManagerImpl.class);

    @Autowired
    private EventManager eventManager;

    @Autowired
    private RelationManager relationManager;

    @Autowired
    private UserService userService;

    @Autowired
    private WorldService worldService;

    @Autowired
    private StaticDataRegistry staticDataRegistry;

    @Autowired
    private WorldDataRegistry worldDataRegistry;

    @Override
    public void changeVp(String worldId, String blockId, int value, boolean isAbsolute) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        PlayerInfo playerInfo = worldData.getPlayerInfoMap().get(blockId);
        if (playerInfo == null) return;
        int newVp = isAbsolute ? value : playerInfo.getVp() + value;
        playerInfo.setVp(Math.max(0, Math.min(newVp, playerInfo.getVpMax())));
    }

    @Override
    public void changeHunger(String worldId, String blockId, int value, boolean isAbsolute) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        PlayerInfo playerInfo = worldData.getPlayerInfoMap().get(blockId);
        if (playerInfo == null) return;
        int newHunger = isAbsolute ? value : playerInfo.getHunger() + value;
        playerInfo.setHunger(Math.max(0, Math.min(newHunger, playerInfo.getHungerMax())));
    }

    @Override
    public void changeThirst(String worldId, String blockId, int value, boolean isAbsolute) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        PlayerInfo playerInfo = worldData.getPlayerInfoMap().get(blockId);
        if (playerInfo == null) return;
        int newThirst = isAbsolute ? value : playerInfo.getThirst() + value;
        playerInfo.setThirst(Math.max(0, Math.min(newThirst, playerInfo.getThirstMax())));
    }

    @Override
    public void changePrecision(String worldId, String blockId, int value, boolean isAbsolute) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        PlayerInfo playerInfo = worldData.getPlayerInfoMap().get(blockId);
        if (playerInfo == null) return;
        int newPrecision = isAbsolute ? value : playerInfo.getPrecision() + value;
        playerInfo.setPrecision(Math.max(0, Math.min(newPrecision, playerInfo.getPrecisionMax())));
    }

    @Override
    public void addExp(String worldId, String blockId, int expVal) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        Map<String, Block> creatureMap = worldData.getCreatureMap();
        Map<String, PlayerInfo> playerInfoMap = worldData.getPlayerInfoMap();
        Block player = creatureMap.get(blockId);
        PlayerInfo playerInfo = playerInfoMap.get(blockId);
        playerInfo.setExp(playerInfo.getExp() + expVal);
        // Check level up
        if (playerInfo.getExp() >= playerInfo.getExpMax()) {
            playerInfo.setExp(0);
            playerInfo.setLevel(playerInfo.getLevel() + 1);
            SkillUtil.updateExpMax(playerInfo);
            eventManager.addEvent(worldId, BlockConstants.BLOCK_CODE_UPGRADE, blockId, player.getWorldCoordinate());
        }
    }

    @Override
    public void updateSkillsByTool(String worldId, String blockId) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        Map<String, Block> creatureMap = worldData.getCreatureMap();
        Map<String, PlayerInfo> playerInfoMap = worldData.getPlayerInfoMap();
        Block player = creatureMap.get(blockId);
        PlayerInfo playerInfo = playerInfoMap.get(blockId);
        SkillUtil.updateHumanSkills(playerInfo);
        Tool tool = playerInfo.getTools().stream()
                .filter(toolStr -> staticDataRegistry.getItemMap().containsKey(toolStr))
                .map(toolStr -> (Tool) staticDataRegistry.getItemMap().get(toolStr))
                .filter(tool1 -> tool1.getItemIndex() == 1)
                .findFirst()
                .orElse(new Tool());
        for (int i = 0; i < tool.getSkills().size() && i < SkillConstants.SKILL_LENGTH; i++) {
            if (null == tool.getSkills().get(i)) {
                continue;
            }
            playerInfo.getSkills().set(i, new Skill(tool.getSkills().get(i)));
        }
    }

    @Override
    public void destroyPlayer(String worldId, String blockId) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        Map<String, Block> creatureMap = worldData.getCreatureMap();
        Map<String, PlayerInfo> playerInfoMap = worldData.getPlayerInfoMap();
        Block player = creatureMap.get(blockId);
        PlayerInfo playerInfo = playerInfoMap.get(blockId);

        // Clear NPC brain if not human
        if (GamePalConstants.PLAYER_TYPE_HUMAN != playerInfo.getPlayerType()) {
            NpcBrain npcBrain = worldData.getNpcBrainMap().get(blockId);
            if (null != npcBrain) {
                npcBrain.getGreenQueue().clear();
                npcBrain.getYellowQueue().clear();
                npcBrain.getRedQueue().clear();
            }
        }

        // Reset player status
        playerInfo.setPlayerStatus(GamePalConstants.PLAYER_STATUS_INIT);

        // Clear bags
        BagInfo bagInfo = worldData.getBagInfoMap().get(blockId);
        if (null != bagInfo) {
            bagInfo.getItems().clear();
            bagInfo.setCapacity(BigDecimal.ZERO);
            bagInfo.setCapacityMax(BigDecimal.valueOf(CreatureConstants.CAPACITY_MAX));
        }
        BagInfo preservedBagInfo = worldData.getPreservedBagInfoMap().get(blockId);
        if (null != preservedBagInfo) {
            preservedBagInfo.getItems().clear();
            preservedBagInfo.setCapacity(BigDecimal.ZERO);
            preservedBagInfo.setCapacityMax(BigDecimal.valueOf(CreatureConstants.CAPACITY_MAX));
        }

        // Reset face direction
        player.getMovementInfo().setFaceDirection(MovementConstants.FACE_DIRECTION_DEFAULT);

        // Dismiss subordinates (inline, no notification)
        playerInfoMap.entrySet().stream()
                .filter(entry -> !entry.getKey().equals(blockId))
                .filter(entry -> StringUtils.isNotBlank(entry.getValue().getBossBlockId()))
                .filter(entry -> entry.getValue().getBossBlockId().equals(blockId))
                .forEach(entry -> {
                    entry.getValue().setBossBlockId("");
                    entry.getValue().setTopBossBlockId(relationManager.findTopBossBlockId(worldId, entry.getKey()));
                });

        // Logoff and remove from world
        userService.logoff(blockId, worldId, "", false);
        // Remove blockId mapping if this block was a human player
        String removedBlockId = player.getBlockInfo().getId();
        worldData.getUserBlockIdMap().values().removeIf(v -> v.equals(removedBlockId));
        worldData.getBlockUserCodeMap().remove(removedBlockId);
        worldData.getCreatureMap().remove(blockId);
        worldData.getPlayerInfoMap().remove(blockId);
        if (GamePalConstants.PLAYER_TYPE_HUMAN != playerInfo.getPlayerType()) {
            worldData.getNpcBrainMap().remove(blockId);
        }
    }
}
