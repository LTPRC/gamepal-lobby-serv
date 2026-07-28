package com.github.ltprc.gamepal.service;

import com.alibaba.fastjson.JSONObject;
import com.github.ltprc.gamepal.dto.GameResponse;
import com.github.ltprc.gamepal.model.creature.PlayerInfo;
import com.github.ltprc.gamepal.model.map.block.Block;
import com.github.ltprc.gamepal.model.map.world.GameWorld;

import java.util.Map;

public interface PlayerService {

    GameResponse updatePlayerInfoCharacter(String userCode, JSONObject req);

    GameResponse generateNotificationMessage(String userCode, String content);

    GameResponse setRelation(String userCode, String nextUserCode, int newRelation, boolean isAbsolute,
                             boolean isNotified);

    Map<String, Integer> getRelationMapByUserCode(String userCode);

    GameResponse changeVp(String userCode, int value, boolean isAbsolute);

    GameResponse changeHunger(String userCode, int value, boolean isAbsolute);

    GameResponse changeThirst(String userCode, int value, boolean isAbsolute);

    GameResponse changePrecision(String userCode, int value, boolean isAbsolute);

    GameResponse useSkill(String userCode, int skillNo, boolean isDown);

    GameResponse setMember(String userCode, String userCode1, String userCode2, boolean isNotified);

    String findTopBossId(final String userCode);

    GameResponse addDrop(String userCode, String itemNo, int amount);

    GameResponse useDrop(String userCode, String dropId);

    GameResponse knockPlayer(String userCode);

    GameResponse killPlayer(String userCode);

    GameResponse pullPlayer(String fromUserCode, String toUserCode);

    GameResponse revivePlayer(String userCode);

    GameResponse destroyPlayer(String userCode);

    GameResponse updateSkillsByTool(String userCode);

    boolean validateActiveness(final GameWorld world, final String id);

    String toReadableString(Block player, PlayerInfo playerInfo);

    String toReadableString(PlayerInfo playerInfo);
}
