package com.github.ltprc.gamepal.manager.impl;

import com.github.ltprc.gamepal.config.BlockConstants;
import com.github.ltprc.gamepal.config.BuffConstants;
import com.github.ltprc.gamepal.config.CreatureConstants;
import com.github.ltprc.gamepal.config.GamePalConstants;
import com.github.ltprc.gamepal.dto.UserResponse;
import com.github.ltprc.gamepal.factory.CreatureFactory;
import com.github.ltprc.gamepal.manager.BuffManager;
import com.github.ltprc.gamepal.manager.CommandManager;
import com.github.ltprc.gamepal.manager.EventManager;
import com.github.ltprc.gamepal.manager.ItemManager;
import com.github.ltprc.gamepal.manager.MovementManager;
import com.github.ltprc.gamepal.manager.NpcManager;
import com.github.ltprc.gamepal.model.creature.PlayerInfo;
import com.github.ltprc.gamepal.model.map.coordinate.Coordinate;
import com.github.ltprc.gamepal.model.map.block.Block;
import com.github.ltprc.gamepal.model.map.region.Region;
import com.github.ltprc.gamepal.model.map.coordinate.WorldCoordinate;
import com.github.ltprc.gamepal.service.PlayerService;
import com.github.ltprc.gamepal.util.BlockUtil;
import com.github.ltprc.gamepal.util.ErrorUtil;
import com.github.ltprc.gamepal.registry.WorldDataRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.UUID;


@Component
public class CommandManagerImpl implements CommandManager {
    @Autowired
    private PlayerService playerService;

    @Autowired
    private NpcManager npcManager;

    @Autowired
    private BuffManager buffManager;

    @Autowired
    private MovementManager movementManager;

    @Autowired
    private EventManager eventManager;

    @Autowired
    private ItemManager itemManager;

    @Autowired
    private WorldDataRegistry worldDataRegistry;

    @Override
    public UserResponse useCommand(String worldId, String blockId, String commandContent) {
        UserResponse rst = UserResponse.success();
        if (null == worldId) {
            return UserResponse.error(ErrorUtil.ERROR_1016);
        }
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        Map<String, Block> creatureMap = worldData.getCreatureMap();
        if (!creatureMap.containsKey(blockId)) {
            return UserResponse.error(ErrorUtil.ERROR_1007);
        }
        Block player = creatureMap.get(blockId);
        Region region = worldData.getRegionMap().get(player.getWorldCoordinate().getRegionNo());
        switch (commandContent) {
            case "nwcagents":
                playerService.generateNotificationMessage(worldId, blockId, "特工们，准备战斗。");
                for (int i = 0; i < 3; i++) {
                    Block agent = npcManager.putSpecificCreatureByRole(worldId, blockId,
                            new WorldCoordinate(player.getWorldCoordinate()), CreatureConstants.NPC_ROLE_MINION);
                    String agentBlockId = agent.getBlockInfo().getId();
                    PlayerInfo playerInfo = worldData.getPlayerInfoMap().get(agentBlockId);
                    CreatureFactory.randomlyPersonalizePlayerInfo(playerInfo, CreatureConstants.GENDER_MALE);
                    itemManager.getItem(worldId, agentBlockId, "o005", 1, false);
                    itemManager.useItem(worldId, agentBlockId, "o005", 1);
                    itemManager.getItem(worldId, agentBlockId, "t002", 1, false);
                    itemManager.useItem(worldId, agentBlockId, "t002", 1);
                    itemManager.getItem(worldId, agentBlockId, "a002", 7, false);
                }
                break;
            case "nwclotsofguns":
                playerService.generateNotificationMessage(worldId, blockId, "全副武装。");
                playerService.addDrop(worldId, blockId, "t000", 1);
                playerService.addDrop(worldId, blockId, "t105", 1);
                playerService.addDrop(worldId, blockId, "t200", 1);
                playerService.addDrop(worldId, blockId, "t201", 1);
                playerService.addDrop(worldId, blockId, "t206", 1);
                playerService.addDrop(worldId, blockId, "t208", 1);
                playerService.addDrop(worldId, blockId, "t209", 1);
                playerService.addDrop(worldId, blockId, "t210", 1);
                playerService.addDrop(worldId, blockId, "t214", 1);
                playerService.addDrop(worldId, blockId, "t220", 1);
                for (int i = 1; i <= 22; i++) {
                    playerService.addDrop(worldId, blockId, "a" + String.format("%03d", i), 100);
                }
                break;
            case "nwcneo":
                playerService.generateNotificationMessage(worldId, blockId, "你要战胜的是你自己。");
                PlayerInfo playerInfo = worldData.getPlayerInfoMap().get(blockId);
                playerInfo.setExp(playerInfo.getExpMax());
                break;
            case "nwctrinity":
                playerService.generateNotificationMessage(worldId, blockId, "枪在手，跟我走。");
                Block trinity = npcManager.putSpecificCreatureByRole(worldId, blockId,
                        new WorldCoordinate(player.getWorldCoordinate()), CreatureConstants.NPC_ROLE_PEER);
                String trinityBlockId = trinity.getBlockInfo().getId();
                playerInfo = worldData.getPlayerInfoMap().get(trinityBlockId);
                CreatureFactory.randomlyPersonalizePlayerInfo(playerInfo, CreatureConstants.GENDER_FEMALE);
                itemManager.getItem(worldId, trinityBlockId, "o004", 1, false);
                itemManager.useItem(worldId, trinityBlockId, "o004", 1);
                itemManager.getItem(worldId, trinityBlockId, "t000", 1, false);
                itemManager.useItem(worldId, trinityBlockId, "t000", 1);
                itemManager.getItem(worldId, trinityBlockId, "a001", 20, false);
                break;
            case "nwcnebuchadnezzar":
                playerService.generateNotificationMessage(worldId, blockId, "跑得快。");
                playerInfo = worldData.getPlayerInfoMap().get(blockId);
                playerService.changeVp(worldId, blockId, playerInfo.getVpMax(), true);
                break;
            case "nwcmorpheus":
                playerService.generateNotificationMessage(worldId, blockId, "自由的灯塔在照耀我前进。");
                playerInfo = worldData.getPlayerInfoMap().get(blockId);
                buffManager.resetBuff(playerInfo);
                break;
            case "nwcwhatisthematrix":
                playerService.generateNotificationMessage(worldId, blockId, "认清现实吧。");
                playerInfo = worldData.getPlayerInfoMap().get(blockId);
                if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_REALISTIC] == 0) {
                    playerInfo.getBuff()[BuffConstants.BUFF_CODE_REALISTIC] = -1;
                } else {
                    playerInfo.getBuff()[BuffConstants.BUFF_CODE_REALISTIC] = 0;
                }
                break;
            case "nwcoracle":
                playerService.generateNotificationMessage(worldId, blockId, "先知带你看世界。");

                String animalBlockId = UUID.randomUUID().toString();
                Block animal = npcManager.createCreature(worldId, GamePalConstants.PLAYER_TYPE_NPC,
                        CreatureConstants.CREATURE_TYPE_ANIMAL, animalBlockId);
                playerInfo = worldData.getPlayerInfoMap().get(animalBlockId);
                playerInfo.setPlayerStatus(GamePalConstants.PLAYER_STATUS_RUNNING);
                playerInfo.setSkinColor(CreatureConstants.SKIN_COLOR_TIGER);
                WorldCoordinate worldCoordinate = new WorldCoordinate(player.getWorldCoordinate().getRegionNo(),
                        player.getWorldCoordinate().getSceneCoordinate(),
                        new Coordinate(
                                player.getWorldCoordinate().getCoordinate().getX().add(BigDecimal.valueOf(3)),
                                player.getWorldCoordinate().getCoordinate().getY(),
                                player.getWorldCoordinate().getCoordinate().getZ()));
                BlockUtil.fixWorldCoordinate(region, worldCoordinate);
                npcManager.putCreature(worldId, animalBlockId, worldCoordinate);

                animalBlockId = UUID.randomUUID().toString();
                animal = npcManager.createCreature(worldId, GamePalConstants.PLAYER_TYPE_NPC,
                        CreatureConstants.CREATURE_TYPE_ANIMAL, animalBlockId);
                playerInfo = worldData.getPlayerInfoMap().get(animalBlockId);
                playerInfo.setPlayerStatus(GamePalConstants.PLAYER_STATUS_RUNNING);
                playerInfo.setSkinColor(CreatureConstants.SKIN_COLOR_FOX);
                worldCoordinate = new WorldCoordinate(player.getWorldCoordinate().getRegionNo(),
                        player.getWorldCoordinate().getSceneCoordinate(),
                        new Coordinate(
                                player.getWorldCoordinate().getCoordinate().getX(),
                                player.getWorldCoordinate().getCoordinate().getY().add(BigDecimal.valueOf(3)),
                                player.getWorldCoordinate().getCoordinate().getZ()));
                BlockUtil.fixWorldCoordinate(region, worldCoordinate);
                npcManager.putCreature(worldId, animalBlockId, worldCoordinate);

                animalBlockId = UUID.randomUUID().toString();
                animal = npcManager.createCreature(worldId, GamePalConstants.PLAYER_TYPE_NPC,
                        CreatureConstants.CREATURE_TYPE_ANIMAL, animalBlockId);
                playerInfo = worldData.getPlayerInfoMap().get(animalBlockId);
                playerInfo.setPlayerStatus(GamePalConstants.PLAYER_STATUS_RUNNING);
                playerInfo.setSkinColor(CreatureConstants.SKIN_COLOR_RACOON);
                worldCoordinate = new WorldCoordinate(player.getWorldCoordinate().getRegionNo(),
                        player.getWorldCoordinate().getSceneCoordinate(),
                        new Coordinate(
                                player.getWorldCoordinate().getCoordinate().getX().subtract(BigDecimal.valueOf(3)),
                                player.getWorldCoordinate().getCoordinate().getY(),
                                player.getWorldCoordinate().getCoordinate().getZ()));
                BlockUtil.fixWorldCoordinate(region, worldCoordinate);
                npcManager.putCreature(worldId, animalBlockId, worldCoordinate);

                animalBlockId = UUID.randomUUID().toString();
                animal = npcManager.createCreature(worldId, GamePalConstants.PLAYER_TYPE_NPC,
                        CreatureConstants.CREATURE_TYPE_ANIMAL, animalBlockId);
                playerInfo = worldData.getPlayerInfoMap().get(animalBlockId);
                playerInfo.setPlayerStatus(GamePalConstants.PLAYER_STATUS_RUNNING);
                playerInfo.setSkinColor(CreatureConstants.SKIN_COLOR_SHEEP);
                worldCoordinate = new WorldCoordinate(player.getWorldCoordinate().getRegionNo(),
                        player.getWorldCoordinate().getSceneCoordinate(),
                        new Coordinate(
                                player.getWorldCoordinate().getCoordinate().getX(),
                                player.getWorldCoordinate().getCoordinate().getY().subtract(BigDecimal.valueOf(3)),
                                player.getWorldCoordinate().getCoordinate().getZ()));
                BlockUtil.fixWorldCoordinate(region, worldCoordinate);
                npcManager.putCreature(worldId, animalBlockId, worldCoordinate);
                break;
            case "nwcignoranceisbliss":
                playerService.generateNotificationMessage(worldId, blockId, "无知是福，不要抬头。");
                for (int i = 0; i < 10; i++) {
                    WorldCoordinate timedBombWc = BlockUtil.locateCoordinateWithDirectionAndDistance(region,
                            player.getWorldCoordinate(),
                            BigDecimal.valueOf(ThreadLocalRandom.current().nextDouble() * 360),
                            BigDecimal.valueOf(ThreadLocalRandom.current().nextDouble() * 10));
                    eventManager.addEvent(worldId, BlockConstants.BLOCK_CODE_TIMED_BOMB, blockId, timedBombWc);

                }
                break;
            case "nwctheconstruct":
                playerService.generateNotificationMessage(worldId, blockId, "财源滚滚。");
                playerInfo = worldData.getPlayerInfoMap().get(blockId);
                playerInfo.setMoney(playerInfo.getMoney() + 100);
                break;
            case "nwcbluepill":
                playerService.generateNotificationMessage(worldId, blockId, "真香，嗝。");
                eventManager.changeHp(worldId, player, 0, true);
                break;
            case "nwcredpill":
                playerService.generateNotificationMessage(worldId, blockId, "我复活辣。");
                playerService.revivePlayer(worldId, blockId);
                break;
            case "nwcthereisnospoon":
                playerService.generateNotificationMessage(worldId, blockId, "我无敌辣。");
                playerInfo = worldData.getPlayerInfoMap().get(blockId);
                if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_INVINCIBLE] == 0) {
                    playerInfo.getBuff()[BuffConstants.BUFF_CODE_INVINCIBLE] = -1;
                } else {
                    playerInfo.getBuff()[BuffConstants.BUFF_CODE_INVINCIBLE] = 0;
                }
                break;
            case "nwczion":
                playerService.generateNotificationMessage(worldId, blockId, "欢迎回家。");
                movementManager.settleCoordinate(worldId, player,
                        worldData.getPlayerInfoMap().get(blockId).getRespawnPoint(), true);
                break;
            default:
                playerService.generateNotificationMessage(worldId, blockId, "无效指令。");
                return UserResponse.error(ErrorUtil.ERROR_1045);
        }
        return rst;
    }
}
