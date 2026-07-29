package com.github.ltprc.gamepal.manager.impl;

import com.github.ltprc.gamepal.config.CreatureConstants;
import com.github.ltprc.gamepal.config.GamePalConstants;
import com.github.ltprc.gamepal.config.MessageConstants;
import com.github.ltprc.gamepal.manager.RelationManager;
import com.github.ltprc.gamepal.model.creature.PlayerInfo;
import com.github.ltprc.gamepal.model.map.block.Block;
import com.github.ltprc.gamepal.model.map.world.GameWorld;
import com.github.ltprc.gamepal.model.message.Message;
import com.github.ltprc.gamepal.service.MessageService;
import com.github.ltprc.gamepal.service.UserService;
import com.github.ltprc.gamepal.registry.WorldDataRegistry;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RelationManagerImpl implements RelationManager {

    private static final Log logger = LogFactory.getLog(RelationManagerImpl.class);
    @Autowired
    private UserService userService;

    @Autowired
    private MessageService messageService;

    @Autowired
    private WorldDataRegistry worldDataRegistry;

    @Override
    public Map<String, Integer> getRelationMap(GameWorld world, String userCode) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());
        Map<String, PlayerInfo> playerInfoMap = worldData.getPlayerInfoMap();
        if (GamePalConstants.PLAYER_TYPE_HUMAN != playerInfoMap.get(userCode).getPlayerType()
                && CreatureConstants.CREATURE_TYPE_HUMAN != playerInfoMap.get(userCode).getCreatureType()) {
            return new ConcurrentHashMap<>();
        }
        Map<String, Map<String, Integer>> relationMap = worldData.getRelationMap();
        if (!relationMap.containsKey(userCode)) {
            relationMap.put(userCode, new ConcurrentHashMap<>());
        }
        return relationMap.get(userCode);
    }

    @Override
    public int setRelation(GameWorld world, String userCode, String nextUserCode, int newRelation, boolean isAbsolute) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());
        Map<String, PlayerInfo> playerInfoMap = worldData.getPlayerInfoMap();
        Map<String, Map<String, Integer>> relationMap = worldData.getRelationMap();

        if (!relationMap.containsKey(userCode)) {
            relationMap.put(userCode, new ConcurrentHashMap<>());
        }
        if (!relationMap.containsKey(nextUserCode)) {
            relationMap.put(nextUserCode, new ConcurrentHashMap<>());
        }
        if (!relationMap.get(userCode).containsKey(nextUserCode)) {
            relationMap.get(userCode).put(nextUserCode, CreatureConstants.RELATION_INIT);
        }
        if (!relationMap.get(nextUserCode).containsKey(userCode)) {
            relationMap.get(nextUserCode).put(userCode, CreatureConstants.RELATION_INIT);
        }
        if (!isAbsolute) {
            newRelation += relationMap.get(userCode).get(nextUserCode);
        }
        newRelation = Math.min(CreatureConstants.RELATION_MAX, Math.max(CreatureConstants.RELATION_MIN, newRelation));

        int oldRelation = relationMap.get(userCode).get(nextUserCode);
        if (newRelation != oldRelation) {
            // Send notifications
            String direction = newRelation > oldRelation ? "提高" : "降低";
            String nextNickname = playerInfoMap.get(nextUserCode).getNickname();
            String myNickname = playerInfoMap.get(userCode).getNickname();
            sendNotification(userCode, "你将对" + nextNickname + "的关系" + direction + "为" + newRelation);
            sendNotification(nextUserCode, myNickname + "将对你的关系" + direction + "为" + newRelation);

            relationMap.get(userCode).put(nextUserCode, newRelation);
            relationMap.get(nextUserCode).put(userCode, newRelation);
        }
        return newRelation;
    }

    @Override
    public String findTopBossId(GameWorld world, String userCode) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());
        Map<String, Block> creatureMap = worldData.getCreatureMap();
        Map<String, PlayerInfo> playerInfoMap = worldData.getPlayerInfoMap();
        if (!creatureMap.containsKey(userCode) || !playerInfoMap.containsKey(userCode)) {
            return userCode;
        }
        Block player = creatureMap.get(userCode);
        PlayerInfo playerInfo = playerInfoMap.get(userCode);
        java.util.Set<String> visited = new java.util.HashSet<>();
        visited.add(userCode);
        while (StringUtils.isNotBlank(playerInfo.getBossId())
                && !playerInfo.getBossId().equals(player.getBlockInfo().getId())) {
            String bossId = playerInfo.getBossId();
            if (!visited.add(bossId) || !creatureMap.containsKey(bossId) || !playerInfoMap.containsKey(bossId)) {
                logger.warn("findTopBossId: broken or cyclic boss chain at " + bossId);
                break;
            }
            player = creatureMap.get(bossId);
            playerInfo = playerInfoMap.get(bossId);
        }
        return player.getBlockInfo().getId();
    }

    /**
     * Set member relationship.
     * @return result code: 0=success(submitted), 1=self-styled, 2=cyclic rejected, 3=relation rejected, 4=not subordinate, 5=dismissed
     */
    @Override
    public int setMember(GameWorld world, String userCode, String userCode1, String userCode2) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());
        Map<String, Block> creatureMap = worldData.getCreatureMap();
        Map<String, PlayerInfo> playerInfoMap = worldData.getPlayerInfoMap();

        if (userCode.equals(userCode1)) {
            if (StringUtils.isBlank(userCode2)) {
                // Self-style: become independent
                playerInfoMap.get(userCode).setBossId(null);
                playerInfoMap.get(userCode).setTopBossId(findTopBossId(world, userCode));
                return 1; // self-styled
            }
            if (!creatureMap.containsKey(userCode2)) {
                return -1; // target not found
            }
            // Check for cyclic relationship
            String nextUserCodeBossId = userCode2;
            while (StringUtils.isNotBlank(nextUserCodeBossId)) {
                if (nextUserCodeBossId.equals(userCode)) {
                    return 2; // cyclic
                }
                nextUserCodeBossId = playerInfoMap.get(nextUserCodeBossId).getBossId();
            }
            // Check relation
            if (ThreadLocalRandom.current().nextInt(CreatureConstants.RELATION_MAX) > getRelationMap(world, userCode).getOrDefault(userCode2, 0)) {
                return 3; // relation rejected
            }
            // Submit to target
            playerInfoMap.get(userCode).setBossId(userCode2);
            playerInfoMap.get(userCode).setTopBossId(findTopBossId(world, userCode));
            return 0; // success - submitted
        } else {
            PlayerInfo playerInfo1 = playerInfoMap.get(userCode1);
            if (!playerInfo1.getBossId().equals(userCode)) {
                return 4; // not subordinate
            } else if (StringUtils.isNotBlank(userCode2)) {
                return -2; // cannot assign subordinate to another (unsupported case)
            } else {
                // Dismiss subordinate
                playerInfo1.setBossId("");
                playerInfo1.setTopBossId(findTopBossId(world, userCode1));
                return 5; // dismissed
            }
        }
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
