package com.github.ltprc.gamepal.service;

import com.alibaba.fastjson.JSONObject;
import com.github.ltprc.gamepal.dto.UserResponse;
import com.github.ltprc.gamepal.model.creature.PlayerInfo;
import com.github.ltprc.gamepal.model.map.block.Block;

import java.util.Map;

public interface PlayerService {

    UserResponse updatePlayerInfoCharacter(String worldId, String blockId, JSONObject req);

    UserResponse generateNotificationMessage(String worldId, String blockId, String content);

    UserResponse setRelation(String worldId, String blockId, String nextBlockId, int newRelation, boolean isAbsolute,
                             boolean isNotified);

    Map<String, Integer> getRelationMapByBlockId(String worldId, String blockId);

    UserResponse changeVp(String worldId, String blockId, int value, boolean isAbsolute);

    UserResponse changeHunger(String worldId, String blockId, int value, boolean isAbsolute);

    UserResponse changeThirst(String worldId, String blockId, int value, boolean isAbsolute);

    UserResponse changePrecision(String worldId, String blockId, int value, boolean isAbsolute);

    UserResponse useSkill(String worldId, String blockId, int skillNo, boolean isDown);

    UserResponse setMember(String worldId, String blockId, String blockId1, String blockId2, boolean isNotified);

    String findTopBossBlockId(String worldId, final String blockId);

    UserResponse addDrop(String worldId, String blockId, String itemNo, int amount);

    UserResponse useDrop(String worldId, String blockId, String dropId);

    UserResponse knockPlayer(String worldId, String blockId);

    UserResponse killPlayer(String worldId, String blockId);

    UserResponse pullPlayer(String worldId, String fromBlockId, String toBlockId);

    UserResponse revivePlayer(String worldId, String blockId);

    UserResponse destroyPlayer(String worldId, String blockId);

    UserResponse updateSkillsByTool(String worldId, String blockId);

    boolean validateActiveness(final String worldId, final String id);

    String toReadableString(Block player, PlayerInfo playerInfo);

    String toReadableString(PlayerInfo playerInfo);
}
