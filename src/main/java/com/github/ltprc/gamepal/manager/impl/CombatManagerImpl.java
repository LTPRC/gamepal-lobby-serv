package com.github.ltprc.gamepal.manager.impl;

import com.github.ltprc.gamepal.config.BlockConstants;
import com.github.ltprc.gamepal.config.BuffConstants;
import com.github.ltprc.gamepal.config.CreatureConstants;
import com.github.ltprc.gamepal.config.FlagConstants;
import com.github.ltprc.gamepal.config.GamePalConstants;
import com.github.ltprc.gamepal.config.MessageConstants;
import com.github.ltprc.gamepal.config.MovementConstants;
import com.github.ltprc.gamepal.manager.BuffManager;
import com.github.ltprc.gamepal.manager.CharacterManager;
import com.github.ltprc.gamepal.manager.CombatManager;
import com.github.ltprc.gamepal.manager.EventManager;
import com.github.ltprc.gamepal.manager.ItemManager;
import com.github.ltprc.gamepal.manager.MovementManager;
import com.github.ltprc.gamepal.manager.NpcManager;
import com.github.ltprc.gamepal.manager.SceneManager;
import com.github.ltprc.gamepal.factory.CreatureFactory;
import com.github.ltprc.gamepal.model.creature.BagInfo;
import com.github.ltprc.gamepal.model.creature.PlayerInfo;
import com.github.ltprc.gamepal.model.map.block.Block;
import com.github.ltprc.gamepal.model.map.coordinate.Coordinate;
import com.github.ltprc.gamepal.model.map.coordinate.WorldCoordinate;
import com.github.ltprc.gamepal.model.map.world.GameWorld;
import com.github.ltprc.gamepal.model.message.Message;
import com.github.ltprc.gamepal.registry.WorldDataRegistry;
import com.github.ltprc.gamepal.service.MessageService;
import com.github.ltprc.gamepal.service.UserService;
import com.github.ltprc.gamepal.util.BlockUtil;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class CombatManagerImpl implements CombatManager {

    private static final Log logger = LogFactory.getLog(CombatManagerImpl.class);

    @Autowired
    private EventManager eventManager;

    @Autowired
    private BuffManager buffManager;

    @Autowired
    private MovementManager movementManager;

    @Autowired
    private ItemManager itemManager;

    @Autowired
    private SceneManager sceneManager;

    @Autowired
    private CharacterManager characterManager;

    @Autowired
    private NpcManager npcManager;

    @Autowired
    private MessageService messageService;

    @Autowired
    private UserService userService;

    @Autowired
    private WorldDataRegistry worldDataRegistry;

    @Override
    public void knockPlayer(GameWorld world, String userCode) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());
        Map<String, Block> creatureMap = worldData.getCreatureMap();
        Map<String, PlayerInfo> playerInfoMap = worldData.getPlayerInfoMap();
        Block player = creatureMap.get(userCode);
        PlayerInfo playerInfo = playerInfoMap.get(userCode);

        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_INVINCIBLE] != 0) {
            return;
        }
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_KNOCKED] != 0) {
            return;
        }

        BlockUtil.limitSpeed(player.getMovementInfo().getSpeed(), BigDecimal.ZERO, BigDecimal.ZERO, null);
        // Reset all skill remaining time
        for (int i = 0; i < playerInfo.getSkills().size(); i++) {
            if (null != playerInfo.getSkills().get(i)) {
                playerInfo.getSkills().get(i).setFrame(playerInfo.getSkills().get(i).getFrameMax());
            }
        }
        if (playerInfo.getPlayerType() != GamePalConstants.PLAYER_TYPE_HUMAN) {
            npcManager.resetNpcBrainQueues(userCode);
        }
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_ONE_HIT] != 0) {
            playerInfo.getBuff()[BuffConstants.BUFF_CODE_KNOCKED] = 0;
        } else if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_KNOCKED] == 0) {
            playerInfo.getBuff()[BuffConstants.BUFF_CODE_KNOCKED] = BuffConstants.BUFF_DEFAULT_FRAME_KNOCKED;
        }
        eventManager.addEvent(world, BlockConstants.BLOCK_CODE_BLEED_SEVERE, userCode,
                player.getWorldCoordinate());
    }

    @Override
    public void killPlayer(GameWorld world, String userCode) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());
        Map<String, Block> creatureMap = worldData.getCreatureMap();
        Map<String, PlayerInfo> playerInfoMap = worldData.getPlayerInfoMap();
        Block player = creatureMap.get(userCode);
        PlayerInfo playerInfo = playerInfoMap.get(userCode);

        BlockUtil.limitSpeed(player.getMovementInfo().getSpeed(), BigDecimal.ZERO, BigDecimal.ZERO, null);
        addPlayerTrophy(world, userCode, playerInfo.getBuff()[BuffConstants.BUFF_CODE_TROPHY] != 0);
        eventManager.changeHp(world, player, 0, true);
        characterManager.changeVp(world, userCode, 0, true);
        characterManager.changeHunger(world, userCode, 0, true);
        characterManager.changeThirst(world, userCode, 0, true);
        characterManager.changePrecision(world, userCode, 0, true);
        eventManager.addEvent(world, BlockConstants.BLOCK_CODE_DECAY, userCode, player.getWorldCoordinate());
        buffManager.resetBuff(playerInfo);
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_REALISTIC] != 0) {
            playerInfo.getBuff()[BuffConstants.BUFF_CODE_DEAD] = -1;
            characterManager.destroyPlayer(world, userCode);
        } else if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_REVIVED] != 0) {
            playerInfo.getBuff()[BuffConstants.BUFF_CODE_DEAD] = BuffConstants.BUFF_DEFAULT_FRAME_DEAD;
        } else {
            playerInfo.getBuff()[BuffConstants.BUFF_CODE_DEAD] = -1;
        }
    }

    @Override
    public void pullPlayer(GameWorld world, String fromUserCode, String toUserCode) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());
        Map<String, Block> creatureMap = worldData.getCreatureMap();
        Map<String, PlayerInfo> playerInfoMap = worldData.getPlayerInfoMap();
        Block player = creatureMap.get(toUserCode);
        PlayerInfo playerInfo = playerInfoMap.get(toUserCode);
        playerInfo.getBuff()[BuffConstants.BUFF_CODE_KNOCKED] = 0;
        eventManager.changeHp(world, player, BigDecimal.valueOf(player.getBlockInfo().getHpMax().get())
                .multiply(BlockConstants.HP_PULL_RATIO).intValue(), true);
        sendNotification(fromUserCode, "你将对方从濒死状态救助了。");
        sendNotification(toUserCode, "你从濒死状态被救助了。");
    }

    @Override
    public void revivePlayer(GameWorld world, String userCode) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());
        Map<String, Block> creatureMap = worldData.getCreatureMap();
        Map<String, PlayerInfo> playerInfoMap = worldData.getPlayerInfoMap();
        Block player = creatureMap.get(userCode);
        PlayerInfo playerInfo = playerInfoMap.get(userCode);
        playerInfo.getBuff()[BuffConstants.BUFF_CODE_DEAD] = 0;
        playerInfo.getBuff()[BuffConstants.BUFF_CODE_KNOCKED] = 0;
        eventManager.changeHp(world, player, BigDecimal.valueOf(player.getBlockInfo().getHpMax().get())
                .multiply(BlockConstants.HP_RESPAWN_RATIO).intValue(), true);
        characterManager.changeVp(world, userCode, playerInfo.getVpMax(), true);
        characterManager.changeHunger(world, userCode, playerInfo.getHungerMax(), true);
        characterManager.changeThirst(world, userCode, playerInfo.getThirstMax(), true);
        characterManager.changePrecision(world, userCode, playerInfo.getPrecisionMax(), true);

        movementManager.settleCoordinate(world, player, playerInfo.getRespawnPoint(), true);

        eventManager.addEvent(world, BlockConstants.BLOCK_CODE_SACRIFICE, userCode, player.getWorldCoordinate());

        buffManager.resetBuff(playerInfo);
    }

    @Override
    public void addPlayerTrophy(GameWorld world, String userCode, boolean hasTrophy) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());
        Map<String, Block> creatureMap = worldData.getCreatureMap();
        Map<String, PlayerInfo> playerInfoMap = worldData.getPlayerInfoMap();
        Block player = creatureMap.get(userCode);
        PlayerInfo playerInfo = playerInfoMap.get(userCode);
        BagInfo bagInfo = worldData.getBagInfoMap().get(userCode);

        Block remainContainer = sceneManager.addOtherBlock(world, player.getWorldCoordinate(),
                playerInfo.getCreatureType() == CreatureConstants.CREATURE_TYPE_HUMAN
                        ? BlockConstants.BLOCK_CODE_HUMAN_REMAIN_DEFAULT
                        : BlockConstants.BLOCK_CODE_ANIMAL_REMAIN_DEFAULT);
        String remainId = remainContainer.getBlockInfo().getId();
        if (playerInfo.getCreatureType() == CreatureConstants.CREATURE_TYPE_HUMAN) {
            PlayerInfo remainPlayerInfo = CreatureFactory.createCreatureInstance(playerInfo.getPlayerType(),
                    playerInfo.getCreatureType());
            CreatureFactory.copyPersonalizedPlayerInfo(playerInfo, remainPlayerInfo);
            remainPlayerInfo.getBuff()[BuffConstants.BUFF_CODE_DEAD] = -1;
            CreatureFactory.copyDisplayedPlayerInfo(playerInfo, remainPlayerInfo);
            playerInfoMap.put(remainId, remainPlayerInfo);
        }

        movementManager.settleAcceleration(world, remainContainer, BlockUtil.locateCoordinateWithDirectionAndDistance(
                new Coordinate(), BigDecimal.valueOf(ThreadLocalRandom.current().nextDouble() * 360),
                BlockConstants.REMAIN_CONTAINER_THROW_RADIUS), null, null);

        if (hasTrophy) {
            Map<String, Integer> itemsMap = new HashMap<>(bagInfo.getItems());
            itemsMap.forEach((key, value) -> {
                itemManager.getItem(world, userCode, key, -value, false);
                itemManager.getItem(world, remainId, key, value, false);
            });
        }
        switch (playerInfo.getCreatureType()) {
            case CreatureConstants.CREATURE_TYPE_HUMAN:
                break;
            case CreatureConstants.CREATURE_TYPE_ANIMAL:
                switch (playerInfo.getSkinColor()) {
                    case CreatureConstants.SKIN_COLOR_PAOFU:
                    case CreatureConstants.SKIN_COLOR_CAT:
                        itemManager.getItem(world, remainId, "c038", ThreadLocalRandom.current().nextInt(2) + 1, false);
                        break;
                    case CreatureConstants.SKIN_COLOR_FROG:
                    case CreatureConstants.SKIN_COLOR_MONKEY:
                    case CreatureConstants.SKIN_COLOR_RACOON:
                        itemManager.getItem(world, remainId, "m004", 1, false);
                        break;
                    case CreatureConstants.SKIN_COLOR_CHICKEN:
                        if (ThreadLocalRandom.current().nextDouble() < 0.25D) {
                            itemManager.getItem(world, remainId, "c040", ThreadLocalRandom.current().nextInt(1) + 1, false);
                        }
                        itemManager.getItem(world, remainId, "c031", ThreadLocalRandom.current().nextInt(2) + 1, false);
                        break;
                    case CreatureConstants.SKIN_COLOR_BUFFALO:
                        if (ThreadLocalRandom.current().nextDouble() < 0.1D) {
                            itemManager.getItem(world, remainId, "j037", ThreadLocalRandom.current().nextInt(2) + 1, false);
                        }
                        if (ThreadLocalRandom.current().nextDouble() < 0.4D) {
                            itemManager.getItem(world, remainId, "m006", ThreadLocalRandom.current().nextInt(2) + 1, false);
                        }
                        if (ThreadLocalRandom.current().nextDouble() < 0.5D) {
                            itemManager.getItem(world, remainId, "m004", ThreadLocalRandom.current().nextInt(3) + 1, false);
                        }
                        itemManager.getItem(world, remainId, "c032", ThreadLocalRandom.current().nextInt(4) + 1, false);
                        break;
                    case CreatureConstants.SKIN_COLOR_FOX:
                        if (ThreadLocalRandom.current().nextDouble() < 0.1D) {
                            itemManager.getItem(world, remainId, "m006", ThreadLocalRandom.current().nextInt(2) + 1, false);
                        }
                        if (ThreadLocalRandom.current().nextDouble() < 0.1D) {
                            itemManager.getItem(world, remainId, "m004", ThreadLocalRandom.current().nextInt(2) + 1, false);
                        }
                        itemManager.getItem(world, remainId, "c037", ThreadLocalRandom.current().nextInt(2) + 1, false);
                        break;
                    case CreatureConstants.SKIN_COLOR_POLAR_BEAR:
                        if (ThreadLocalRandom.current().nextDouble() < 0.5D) {
                            itemManager.getItem(world, remainId, "j191", ThreadLocalRandom.current().nextInt(4) + 1, false);
                        }
                        if (ThreadLocalRandom.current().nextDouble() < 0.5D) {
                            itemManager.getItem(world, remainId, "m006", ThreadLocalRandom.current().nextInt(2) + 1, false);
                        }
                        if (ThreadLocalRandom.current().nextDouble() < 0.1D) {
                            itemManager.getItem(world, remainId, "m004", ThreadLocalRandom.current().nextInt(2) + 1, false);
                        }
                        break;
                    case CreatureConstants.SKIN_COLOR_SHEEP:
                        if (ThreadLocalRandom.current().nextDouble() < 0.1D) {
                            itemManager.getItem(world, remainId, "m006", ThreadLocalRandom.current().nextInt(2) + 1, false);
                        }
                        itemManager.getItem(world, remainId, "c034", ThreadLocalRandom.current().nextInt(2) + 1, false);
                        break;
                    case CreatureConstants.SKIN_COLOR_TIGER:
                        if (ThreadLocalRandom.current().nextDouble() < 0.5D) {
                            itemManager.getItem(world, remainId, "j191", ThreadLocalRandom.current().nextInt(4) + 1, false);
                        }
                        if (ThreadLocalRandom.current().nextDouble() < 0.5D) {
                            itemManager.getItem(world, remainId, "m006", ThreadLocalRandom.current().nextInt(2) + 1, false);
                        }
                        if (ThreadLocalRandom.current().nextDouble() < 0.5D) {
                            itemManager.getItem(world, remainId, "m004", ThreadLocalRandom.current().nextInt(3) + 1, false);
                        }
                        break;
                    case CreatureConstants.SKIN_COLOR_DOG:
                        if (ThreadLocalRandom.current().nextDouble() < 0.1D) {
                            itemManager.getItem(world, remainId, "j063", 1, false);
                        }
                        if (ThreadLocalRandom.current().nextDouble() < 0.1D) {
                            itemManager.getItem(world, remainId, "j193", 1, false);
                        }
                        if (ThreadLocalRandom.current().nextDouble() < 0.25D) {
                            itemManager.getItem(world, remainId, "j191", ThreadLocalRandom.current().nextInt(4) + 1, false);
                        }
                        if (ThreadLocalRandom.current().nextDouble() < 0.2D) {
                            itemManager.getItem(world, remainId, "m006", ThreadLocalRandom.current().nextInt(2) + 1, false);
                        }
                        if (ThreadLocalRandom.current().nextDouble() < 0.1D) {
                            itemManager.getItem(world, remainId, "m004", ThreadLocalRandom.current().nextInt(2) + 1, false);
                        }
                        itemManager.getItem(world, remainId, "c037", ThreadLocalRandom.current().nextInt(2) + 1, false);
                        break;
                    case CreatureConstants.SKIN_COLOR_WOLF:
                        if (ThreadLocalRandom.current().nextDouble() < 0.5D) {
                            itemManager.getItem(world, remainId, "j191", ThreadLocalRandom.current().nextInt(4) + 1, false);
                        }
                        if (ThreadLocalRandom.current().nextDouble() < 0.2D) {
                            itemManager.getItem(world, remainId, "m006", ThreadLocalRandom.current().nextInt(2) + 1, false);
                        }
                        if (ThreadLocalRandom.current().nextDouble() < 0.2D) {
                            itemManager.getItem(world, remainId, "m004", ThreadLocalRandom.current().nextInt(2) + 1, false);
                        }
                        itemManager.getItem(world, remainId, "c037", ThreadLocalRandom.current().nextInt(3) + 1, false);
                        break;
                    case CreatureConstants.SKIN_COLOR_BOAR:
                        if (ThreadLocalRandom.current().nextDouble() < 0.5D) {
                            itemManager.getItem(world, remainId, "j191", ThreadLocalRandom.current().nextInt(4) + 1, false);
                        }
                        if (ThreadLocalRandom.current().nextDouble() < 0.4D) {
                            itemManager.getItem(world, remainId, "m006", ThreadLocalRandom.current().nextInt(2) + 1, false);
                        }
                        if (ThreadLocalRandom.current().nextDouble() < 0.5D) {
                            itemManager.getItem(world, remainId, "m004", ThreadLocalRandom.current().nextInt(3) + 1, false);
                        }
                        break;
                    case CreatureConstants.SKIN_COLOR_HORSE:
                        if (ThreadLocalRandom.current().nextDouble() < 0.1D) {
                            itemManager.getItem(world, remainId, "m006", ThreadLocalRandom.current().nextInt(2) + 1, false);
                        }
                        if (ThreadLocalRandom.current().nextDouble() < 0.1D) {
                            itemManager.getItem(world, remainId, "m004", ThreadLocalRandom.current().nextInt(2) + 1, false);
                        }
                        itemManager.getItem(world, remainId, "c036", ThreadLocalRandom.current().nextInt(2) + 1, false);
                        break;
                    default:
                        logger.warn("Unknown animal skin color: " + playerInfo.getSkinColor());
                        return;
                }
                break;
            default:
                logger.warn("Unknown creature type: " + playerInfo.getCreatureType());
                return;
        }
        worldData.getFlagMap().get(userCode)[FlagConstants.FLAG_UPDATE_ITEMS] = true;
        worldData.getFlagMap().get(userCode)[FlagConstants.FLAG_UPDATE_INTERACTED_ITEMS] = true;
    }

    private void sendNotification(String userCode, String content) {
        GameWorld world = userService.getWorldByUserCode(userCode);
        if (world == null) return;
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());
        Map<String, Block> creatureMap = worldData.getCreatureMap();
        if (!creatureMap.containsKey(userCode)) return;
        Map<String, PlayerInfo> playerInfoMap = worldData.getPlayerInfoMap();
        if (!playerInfoMap.containsKey(userCode)) return;
        if (playerInfoMap.get(userCode).getPlayerType() != GamePalConstants.PLAYER_TYPE_HUMAN) return;

        Message message = new Message();
        message.setType(MessageConstants.MESSAGE_TYPE_PRINTED);
        message.setScope(MessageConstants.SCOPE_SELF);
        message.setFromUserCode(userCode);
        message.setToUserCode(userCode);
        message.setContent(content);
        messageService.collectMessage(userCode, message);
    }
}
