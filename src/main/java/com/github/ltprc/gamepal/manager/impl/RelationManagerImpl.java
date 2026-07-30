package com.github.ltprc.gamepal.manager.impl;

import com.github.ltprc.gamepal.config.CreatureConstants;
import com.github.ltprc.gamepal.config.GamePalConstants;
import com.github.ltprc.gamepal.config.MessageConstants;
import com.github.ltprc.gamepal.manager.RelationManager;
import com.github.ltprc.gamepal.model.creature.PlayerInfo;
import com.github.ltprc.gamepal.model.map.block.Block;
import com.github.ltprc.gamepal.model.message.Message;
import com.github.ltprc.gamepal.service.MessageService;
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
    private MessageService messageService;

    @Autowired
    private WorldDataRegistry worldDataRegistry;

    @Override
    public Map<String, Integer> getRelationMap(String worldId, String blockId) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        Map<String, PlayerInfo> playerInfoMap = worldData.getPlayerInfoMap();
        if (GamePalConstants.PLAYER_TYPE_HUMAN != playerInfoMap.get(blockId).getPlayerType()
                && CreatureConstants.CREATURE_TYPE_HUMAN != playerInfoMap.get(blockId).getCreatureType()) {
            return new ConcurrentHashMap<>();
        }
        Map<String, Map<String, Integer>> relationMap = worldData.getRelationMap();
        if (!relationMap.containsKey(blockId)) {
            relationMap.put(blockId, new ConcurrentHashMap<>());
        }
        return relationMap.get(blockId);
    }

    @Override
    public int setRelation(String worldId, String blockId, String nextBlockId, int newRelation, boolean isAbsolute) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        Map<String, PlayerInfo> playerInfoMap = worldData.getPlayerInfoMap();
        Map<String, Map<String, Integer>> relationMap = worldData.getRelationMap();

        if (!relationMap.containsKey(blockId)) {
            relationMap.put(blockId, new ConcurrentHashMap<>());
        }
        if (!relationMap.containsKey(nextBlockId)) {
            relationMap.put(nextBlockId, new ConcurrentHashMap<>());
        }
        if (!relationMap.get(blockId).containsKey(nextBlockId)) {
            relationMap.get(blockId).put(nextBlockId, CreatureConstants.RELATION_INIT);
        }
        if (!relationMap.get(nextBlockId).containsKey(blockId)) {
            relationMap.get(nextBlockId).put(blockId, CreatureConstants.RELATION_INIT);
        }
        if (!isAbsolute) {
            newRelation += relationMap.get(blockId).get(nextBlockId);
        }
        newRelation = Math.min(CreatureConstants.RELATION_MAX, Math.max(CreatureConstants.RELATION_MIN, newRelation));

        int oldRelation = relationMap.get(blockId).get(nextBlockId);
        if (newRelation != oldRelation) {
            // Send notifications
            String direction = newRelation > oldRelation ? "提高" : "降低";
            String nextNickname = playerInfoMap.get(nextBlockId).getNickname();
            String myNickname = playerInfoMap.get(blockId).getNickname();
            sendNotification(worldId, blockId, "你将对" + nextNickname + "的关系" + direction + "为" + newRelation);
            sendNotification(worldId, nextBlockId, myNickname + "将对你的关系" + direction + "为" + newRelation);

            relationMap.get(blockId).put(nextBlockId, newRelation);
            relationMap.get(nextBlockId).put(blockId, newRelation);
        }
        return newRelation;
    }

    @Override
    public String findTopBossBlockId(String worldId, String blockId) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        Map<String, Block> creatureMap = worldData.getCreatureMap();
        Map<String, PlayerInfo> playerInfoMap = worldData.getPlayerInfoMap();
        if (!creatureMap.containsKey(blockId) || !playerInfoMap.containsKey(blockId)) {
            return blockId;
        }
        Block player = creatureMap.get(blockId);
        PlayerInfo playerInfo = playerInfoMap.get(blockId);
        java.util.Set<String> visited = new java.util.HashSet<>();
        visited.add(blockId);
        while (StringUtils.isNotBlank(playerInfo.getBossBlockId())
                && !playerInfo.getBossBlockId().equals(player.getBlockInfo().getId())) {
            String bossBlockId = playerInfo.getBossBlockId();
            if (!visited.add(bossBlockId) || !creatureMap.containsKey(bossBlockId) || !playerInfoMap.containsKey(bossBlockId)) {
                logger.warn("findTopBossBlockId: broken or cyclic boss chain at " + bossBlockId);
                break;
            }
            player = creatureMap.get(bossBlockId);
            playerInfo = playerInfoMap.get(bossBlockId);
        }
        return player.getBlockInfo().getId();
    }

    /**
     * Set member relationship.
     * @return result code: 0=success(submitted), 1=self-styled, 2=cyclic rejected, 3=relation rejected, 4=not subordinate, 5=dismissed
     */
    @Override
    public int setMember(String worldId, String blockId, String blockId1, String blockId2) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        Map<String, Block> creatureMap = worldData.getCreatureMap();
        Map<String, PlayerInfo> playerInfoMap = worldData.getPlayerInfoMap();

        if (blockId.equals(blockId1)) {
            if (StringUtils.isBlank(blockId2)) {
                // Self-style: become independent
                playerInfoMap.get(blockId).setBossBlockId(null);
                playerInfoMap.get(blockId).setTopBossBlockId(findTopBossBlockId(worldId, blockId));
                return 1; // self-styled
            }
            if (!creatureMap.containsKey(blockId2)) {
                return -1; // target not found
            }
            // Check for cyclic relationship
            String nextBlockIdBossBlockId = blockId2;
            while (StringUtils.isNotBlank(nextBlockIdBossBlockId)) {
                if (nextBlockIdBossBlockId.equals(blockId)) {
                    return 2; // cyclic
                }
                nextBlockIdBossBlockId = playerInfoMap.get(nextBlockIdBossBlockId).getBossBlockId();
            }
            // Check relation
            if (ThreadLocalRandom.current().nextInt(CreatureConstants.RELATION_MAX) > getRelationMap(worldId, blockId).getOrDefault(blockId2, 0)) {
                return 3; // relation rejected
            }
            // Submit to target
            playerInfoMap.get(blockId).setBossBlockId(blockId2);
            playerInfoMap.get(blockId).setTopBossBlockId(findTopBossBlockId(worldId, blockId));
            return 0; // success - submitted
        } else {
            PlayerInfo playerInfo1 = playerInfoMap.get(blockId1);
            if (!playerInfo1.getBossBlockId().equals(blockId)) {
                return 4; // not subordinate
            } else if (StringUtils.isNotBlank(blockId2)) {
                return -2; // cannot assign subordinate to another (unsupported case)
            } else {
                // Dismiss subordinate
                playerInfo1.setBossBlockId("");
                playerInfo1.setTopBossBlockId(findTopBossBlockId(worldId, blockId1));
                return 5; // dismissed
            }
        }
    }

    private void sendNotification(String worldId, String blockId, String content) {
        if (worldId == null) return;
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        Map<String, Block> creatureMap = worldData.getCreatureMap();
        if (!creatureMap.containsKey(blockId)) return;
        Map<String, PlayerInfo> playerInfoMap = worldData.getPlayerInfoMap();
        if (!playerInfoMap.containsKey(blockId)) return;
        if (playerInfoMap.get(blockId).getPlayerType() != GamePalConstants.PLAYER_TYPE_HUMAN) return;

        Message message = new Message();
        message.setType(MessageConstants.MESSAGE_TYPE_PRINTED);
        message.setScope(MessageConstants.SCOPE_SELF);
        message.setFromBlockId(blockId);
        message.setToBlockId(blockId);
        message.setContent(content);
        messageService.collectMessage(worldId, blockId, message);
    }
}
