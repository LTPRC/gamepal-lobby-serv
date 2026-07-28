package com.github.ltprc.gamepal.service;

import com.alibaba.fastjson.JSONObject;
import com.github.ltprc.gamepal.dto.UserResponse;
import com.github.ltprc.gamepal.model.creature.PlayerInfo;
import com.github.ltprc.gamepal.model.map.block.Block;
import com.github.ltprc.gamepal.model.map.world.GameWorld;

import java.util.Map;

public interface PlayerService {

    UserResponse updatePlayerInfoCharacter(String userCode, JSONObject req);

    UserResponse generateNotificationMessage(String userCode, String content);

    UserResponse setRelation(String userCode, String nextUserCode, int newRelation, boolean isAbsolute,
                             boolean isNotified);

    Map<String, Integer> getRelationMapByUserCode(String userCode);

    UserResponse changeVp(String userCode, int value, boolean isAbsolute);

    UserResponse changeHunger(String userCode, int value, boolean isAbsolute);

    UserResponse changeThirst(String userCode, int value, boolean isAbsolute);

    UserResponse changePrecision(String userCode, int value, boolean isAbsolute);

    UserResponse useSkill(String userCode, int skillNo, boolean isDown);

    UserResponse setMember(String userCode, String userCode1, String userCode2, boolean isNotified);

    String findTopBossId(final String userCode);

    UserResponse addDrop(String userCode, String itemNo, int amount);

    UserResponse useDrop(String userCode, String dropId);

    UserResponse knockPlayer(String userCode);

    UserResponse killPlayer(String userCode);

    UserResponse pullPlayer(String fromUserCode, String toUserCode);

    UserResponse revivePlayer(String userCode);

    UserResponse destroyPlayer(String userCode);

    UserResponse updateSkillsByTool(String userCode);

    boolean validateActiveness(final GameWorld world, final String id);

    String toReadableString(Block player, PlayerInfo playerInfo);

    String toReadableString(PlayerInfo playerInfo);
}
