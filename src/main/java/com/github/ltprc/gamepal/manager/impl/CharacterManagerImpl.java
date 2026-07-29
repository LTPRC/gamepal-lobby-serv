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
import com.github.ltprc.gamepal.model.map.world.GameWorld;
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
    public void changeVp(GameWorld world, String userCode, int value, boolean isAbsolute) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());
        PlayerInfo playerInfo = worldData.getPlayerInfoMap().get(userCode);
        if (playerInfo == null) return;
        int newVp = isAbsolute ? value : playerInfo.getVp() + value;
        playerInfo.setVp(Math.max(0, Math.min(newVp, playerInfo.getVpMax())));
    }

    @Override
    public void changeHunger(GameWorld world, String userCode, int value, boolean isAbsolute) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());
        PlayerInfo playerInfo = worldData.getPlayerInfoMap().get(userCode);
        if (playerInfo == null) return;
        int newHunger = isAbsolute ? value : playerInfo.getHunger() + value;
        playerInfo.setHunger(Math.max(0, Math.min(newHunger, playerInfo.getHungerMax())));
    }

    @Override
    public void changeThirst(GameWorld world, String userCode, int value, boolean isAbsolute) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());
        PlayerInfo playerInfo = worldData.getPlayerInfoMap().get(userCode);
        if (playerInfo == null) return;
        int newThirst = isAbsolute ? value : playerInfo.getThirst() + value;
        playerInfo.setThirst(Math.max(0, Math.min(newThirst, playerInfo.getThirstMax())));
    }

    @Override
    public void changePrecision(GameWorld world, String userCode, int value, boolean isAbsolute) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());
        PlayerInfo playerInfo = worldData.getPlayerInfoMap().get(userCode);
        if (playerInfo == null) return;
        int newPrecision = isAbsolute ? value : playerInfo.getPrecision() + value;
        playerInfo.setPrecision(Math.max(0, Math.min(newPrecision, playerInfo.getPrecisionMax())));
    }

    @Override
    public void addExp(GameWorld world, String userCode, int expVal) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());
        Map<String, Block> creatureMap = worldData.getCreatureMap();
        Map<String, PlayerInfo> playerInfoMap = worldData.getPlayerInfoMap();
        Block player = creatureMap.get(userCode);
        PlayerInfo playerInfo = playerInfoMap.get(userCode);
        playerInfo.setExp(playerInfo.getExp() + expVal);
        // Check level up
        if (playerInfo.getExp() >= playerInfo.getExpMax()) {
            playerInfo.setExp(0);
            playerInfo.setLevel(playerInfo.getLevel() + 1);
            SkillUtil.updateExpMax(playerInfo);
            eventManager.addEvent(world, BlockConstants.BLOCK_CODE_UPGRADE, userCode, player.getWorldCoordinate());
        }
    }

    @Override
    public void updateSkillsByTool(GameWorld world, String userCode) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());
        Map<String, Block> creatureMap = worldData.getCreatureMap();
        Map<String, PlayerInfo> playerInfoMap = worldData.getPlayerInfoMap();
        Block player = creatureMap.get(userCode);
        PlayerInfo playerInfo = playerInfoMap.get(userCode);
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
    public void destroyPlayer(GameWorld world, String userCode) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());
        Map<String, Block> creatureMap = worldData.getCreatureMap();
        Map<String, PlayerInfo> playerInfoMap = worldData.getPlayerInfoMap();
        Block player = creatureMap.get(userCode);
        PlayerInfo playerInfo = playerInfoMap.get(userCode);

        // Clear NPC brain if not human
        if (GamePalConstants.PLAYER_TYPE_HUMAN != playerInfo.getPlayerType()) {
            NpcBrain npcBrain = worldData.getNpcBrainMap().get(userCode);
            if (null != npcBrain) {
                npcBrain.getGreenQueue().clear();
                npcBrain.getYellowQueue().clear();
                npcBrain.getRedQueue().clear();
            }
        }

        // Reset player status
        playerInfo.setPlayerStatus(GamePalConstants.PLAYER_STATUS_INIT);

        // Clear bags
        BagInfo bagInfo = worldData.getBagInfoMap().get(userCode);
        if (null != bagInfo) {
            bagInfo.getItems().clear();
            bagInfo.setCapacity(BigDecimal.ZERO);
            bagInfo.setCapacityMax(BigDecimal.valueOf(CreatureConstants.CAPACITY_MAX));
        }
        BagInfo preservedBagInfo = worldData.getPreservedBagInfoMap().get(userCode);
        if (null != preservedBagInfo) {
            preservedBagInfo.getItems().clear();
            preservedBagInfo.setCapacity(BigDecimal.ZERO);
            preservedBagInfo.setCapacityMax(BigDecimal.valueOf(CreatureConstants.CAPACITY_MAX));
        }

        // Reset face direction
        player.getMovementInfo().setFaceDirection(MovementConstants.FACE_DIRECTION_DEFAULT);

        // Dismiss subordinates (inline, no notification)
        playerInfoMap.entrySet().stream()
                .filter(entry -> !entry.getKey().equals(userCode))
                .filter(entry -> StringUtils.isNotBlank(entry.getValue().getBossId()))
                .filter(entry -> entry.getValue().getBossId().equals(userCode))
                .forEach(entry -> {
                    entry.getValue().setBossId("");
                    entry.getValue().setTopBossId(relationManager.findTopBossId(world, entry.getKey()));
                });

        // Logoff and remove from world
        userService.logoff(userCode, "", false);
        worldData.getCreatureMap().remove(userCode);
        worldData.getPlayerInfoMap().remove(userCode);
        if (GamePalConstants.PLAYER_TYPE_HUMAN != playerInfo.getPlayerType()) {
            worldData.getNpcBrainMap().remove(userCode);
        }
    }
}
