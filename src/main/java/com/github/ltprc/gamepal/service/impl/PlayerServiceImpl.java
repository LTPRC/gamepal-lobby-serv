package com.github.ltprc.gamepal.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.github.ltprc.gamepal.config.BlockConstants;
import com.github.ltprc.gamepal.config.BuffConstants;
import com.github.ltprc.gamepal.config.CreatureConstants;
import com.github.ltprc.gamepal.config.GamePalConstants;
import com.github.ltprc.gamepal.config.MessageConstants;
import com.github.ltprc.gamepal.config.MissionConstants;
import com.github.ltprc.gamepal.config.SkillConstants;
import com.github.ltprc.gamepal.dto.UserResponse;
import com.github.ltprc.gamepal.manager.BuffManager;
import com.github.ltprc.gamepal.manager.CharacterManager;
import com.github.ltprc.gamepal.manager.CombatManager;
import com.github.ltprc.gamepal.manager.EventManager;
import com.github.ltprc.gamepal.manager.ItemManager;
import com.github.ltprc.gamepal.manager.MovementManager;
import com.github.ltprc.gamepal.manager.NpcManager;
import com.github.ltprc.gamepal.manager.RelationManager;
import com.github.ltprc.gamepal.manager.SceneManager;
import com.github.ltprc.gamepal.manager.SkillManager;
import com.github.ltprc.gamepal.model.message.Message;
import com.github.ltprc.gamepal.model.creature.BagInfo;
import com.github.ltprc.gamepal.model.creature.MissionInfo;
import com.github.ltprc.gamepal.model.creature.PlayerInfo;
import com.github.ltprc.gamepal.model.item.Item;
import com.github.ltprc.gamepal.model.map.block.Block;
import com.github.ltprc.gamepal.service.MessageService;
import com.github.ltprc.gamepal.service.PlayerService;
import com.github.ltprc.gamepal.service.UserService;
import com.github.ltprc.gamepal.service.WorldService;
import com.github.ltprc.gamepal.util.ErrorUtil;
import com.github.ltprc.gamepal.registry.WorldDataRegistry;
import com.github.ltprc.gamepal.registry.StaticDataRegistry;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.AbstractMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PlayerServiceImpl implements PlayerService {

    private static final Log logger = LogFactory.getLog(PlayerServiceImpl.class);
    @Autowired
    private UserService userService;

    @Autowired
    private MessageService messageService;

    @Autowired
    private WorldService worldService;

    @Autowired
    private MovementManager movementManager;

    @Autowired
    private SceneManager sceneManager;

    @Autowired
    private NpcManager npcManager;

    @Autowired
    private BuffManager buffManager;

    @Autowired
    private EventManager eventManager;

    @Autowired
    private ItemManager itemManager;

    @Autowired
    private SkillManager skillManager;

    @Autowired
    private CharacterManager characterManager;

    @Autowired
    private RelationManager relationManager;

    @Autowired
    private CombatManager combatManager;

    @Autowired
    private WorldDataRegistry worldDataRegistry;

    @Autowired
    private StaticDataRegistry staticDataRegistry;

    @Override
    public UserResponse updatePlayerInfoCharacter(String worldId, String blockId, JSONObject req) {
        UserResponse rst = UserResponse.success();
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        Map<String, Block> creatureMap = worldData.getCreatureMap();
        if (!creatureMap.containsKey(blockId)) {
            return UserResponse.error(ErrorUtil.ERROR_1007);
        }
        Map<String, PlayerInfo> playerInfoMap = worldData.getPlayerInfoMap();
        if (!playerInfoMap.containsKey(blockId)) {
            return UserResponse.error(ErrorUtil.ERROR_1007);
        }
        Block player = creatureMap.get(blockId);
        PlayerInfo playerInfo = playerInfoMap.get(blockId);
        boolean hasChange = false;
        Integer playerStatus = req.getInteger("playerStatus");
        if (null != playerStatus && playerInfo.getPlayerStatus() != playerStatus) {
            playerInfo.setPlayerStatus(playerStatus);
            hasChange = true;
        }
        String firstName = req.getString("firstName");
        if (StringUtils.isNotBlank(firstName) && !StringUtils.equals(playerInfo.getFirstName(), firstName)) {
            playerInfo.setFirstName(firstName);
            hasChange = true;
        }
        String lastName = req.getString("lastName");
        if (StringUtils.isNotBlank(lastName) && !StringUtils.equals(playerInfo.getLastName(), lastName)) {
            playerInfo.setLastName(lastName);
            hasChange = true;
        }
        String nickname = req.getString("nickname");
        if (StringUtils.isNotBlank(nickname) && !StringUtils.equals(playerInfo.getNickname(), nickname)) {
            playerInfo.setNickname(nickname);
            hasChange = true;
        }
        String nameColor = req.getString("nameColor");
        if (StringUtils.isNotBlank(nameColor) && !StringUtils.equals(playerInfo.getNameColor(), nameColor)) {
            playerInfo.setNameColor(nameColor);
            hasChange = true;
        }
        Integer creatureType = req.getInteger("creatureType");
        if (null != creatureType && playerInfo.getCreatureType() != creatureType) {
            playerInfo.setCreatureType(creatureType);
            hasChange = true;
        }
        Integer gender = req.getInteger("gender");
        if (null != gender && playerInfo.getGender() != gender) {
            playerInfo.setGender(gender);
            hasChange = true;
        }
        Integer skinColor = req.getInteger("skinColor");
        if (null != skinColor && playerInfo.getSkinColor() != skinColor) {
            playerInfo.setSkinColor(skinColor);
            hasChange = true;
        }
        Integer breastType = req.getInteger("breastType");
        if (null != breastType && playerInfo.getBreastType() != breastType) {
            playerInfo.setBreastType(breastType);
            hasChange = true;
        }
        Integer accessories = req.getInteger("accessories");
        if (null != accessories && playerInfo.getAccessories() != accessories) {
            playerInfo.setAccessories(accessories);
            hasChange = true;
        }
        Integer hairstyle = req.getInteger("hairstyle");
        if (null != hairstyle && playerInfo.getHairstyle() != hairstyle) {
            playerInfo.setHairstyle(hairstyle);
            hasChange = true;
        }
        String hairColor = req.getString("hairColor");
        if (StringUtils.isNotBlank(hairColor) && !StringUtils.equals(playerInfo.getHairColor(), hairColor)) {
            playerInfo.setHairColor(hairColor);
            hasChange = true;
        }
        Integer eyes = req.getInteger("eyes");
        if (null != eyes && playerInfo.getEyes() != eyes) {
            playerInfo.setEyes(eyes);
            hasChange = true;
        }
        Integer nose = req.getInteger("nose");
        if (null != nose && playerInfo.getNose() != nose) {
            playerInfo.setNose(nose);
            hasChange = true;
        }
        Integer mouth = req.getInteger("mouth");
        if (null != mouth && playerInfo.getMouth() != mouth) {
            playerInfo.setMouth(mouth);
            hasChange = true;
        }
        Integer tongue = req.getInteger("tongue");
        if (null != tongue && playerInfo.getTongue() != tongue) {
            playerInfo.setTongue(tongue);
            hasChange = true;
        }
        Integer eyebrows = req.getInteger("eyebrows");
        if (null != eyebrows && playerInfo.getEyebrows() != eyebrows) {
            playerInfo.setEyebrows(eyebrows);
            hasChange = true;
        }
        Integer moustache = req.getInteger("moustache");
        if (null != moustache && playerInfo.getMoustache() != moustache) {
            playerInfo.setMoustache(moustache);
            hasChange = true;
        }
        Integer beard = req.getInteger("beard");
        if (null != beard && playerInfo.getBeard() != beard) {
            playerInfo.setBeard(beard);
            hasChange = true;
        }
        JSONArray faceCoefs = req.getJSONArray("faceCoefs");
        if (null != faceCoefs) {
            playerInfo.setFaceCoefs(new int[CreatureConstants.FACE_COEFS_LENGTH]);
            for (int i = 0; i < CreatureConstants.FACE_COEFS_LENGTH; i++) {
                if (playerInfo.getFaceCoefs()[i] != faceCoefs.getInteger(i)) {
                    playerInfo.getFaceCoefs()[i] = faceCoefs.getInteger(i);
                }
            }
            hasChange = true;
        }
        String avatar = req.getString("avatar");
        if (StringUtils.isNotBlank(avatar) && !StringUtils.equals(playerInfo.getAvatar(), avatar)) {
            playerInfo.setAvatar(avatar);
            hasChange = true;
        }
        if (hasChange) {
            long timestamp = System.currentTimeMillis();
            player.getBlockInfo().setTimeUpdated(timestamp);
        }
        return rst;
    }

    @Override
    public UserResponse generateNotificationMessage(String worldId, String blockId, String content) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        Map<String, Block> creatureMap = worldData.getCreatureMap();
        if (!creatureMap.containsKey(blockId)) {
            return UserResponse.error(ErrorUtil.ERROR_1007);
        }
        Map<String, PlayerInfo> playerInfoMap = worldData.getPlayerInfoMap();
        if (!playerInfoMap.containsKey(blockId)) {
            return UserResponse.error(ErrorUtil.ERROR_1007);
        }
        Block player = creatureMap.get(blockId);
        PlayerInfo playerInfo = playerInfoMap.get(blockId);
        // Only human can receive message 24/09/30
        if (playerInfo.getPlayerType() != GamePalConstants.PLAYER_TYPE_HUMAN) {
            return UserResponse.error(ErrorUtil.ERROR_1039);
        }
        Message message = new Message();
        message.setType(MessageConstants.MESSAGE_TYPE_PRINTED);
        message.setScope(MessageConstants.SCOPE_SELF);
        message.setFromBlockId(blockId);
        message.setToBlockId(blockId);
        message.setContent(content);
        return messageService.collectMessage(worldId, blockId, message);
    }

    @Override
    public Map<String, Integer> getRelationMapByBlockId(String worldId, String blockId) {
        return relationManager.getRelationMap(worldId, blockId);
    }

    /**
     * Only human player has relation records
     * @param blockId
     * @param nextBlockId
     * @param newRelation
     * @param isAbsolute
     * @return :
     */
    @Override
    public UserResponse setRelation(String worldId, String blockId, String nextBlockId, int newRelation, boolean isAbsolute,
                                    boolean isNotified) {
        UserResponse rst = UserResponse.success();
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        if (!worldData.getCreatureMap().containsKey(blockId)
                || !worldData.getCreatureMap().containsKey(nextBlockId)
                || !worldData.getPlayerInfoMap().containsKey(blockId)
                || !worldData.getPlayerInfoMap().containsKey(nextBlockId)) {
            return UserResponse.error(ErrorUtil.ERROR_1007);
        }
        Map<String, PlayerInfo> playerInfoMap = worldData.getPlayerInfoMap();
        if ((GamePalConstants.PLAYER_TYPE_HUMAN != playerInfoMap.get(blockId).getPlayerType()
                && CreatureConstants.CREATURE_TYPE_HUMAN != playerInfoMap.get(blockId).getCreatureType())
                || (GamePalConstants.PLAYER_TYPE_HUMAN != playerInfoMap.get(nextBlockId).getPlayerType()
                && CreatureConstants.CREATURE_TYPE_HUMAN != playerInfoMap.get(nextBlockId).getCreatureType())) {
            return UserResponse.error(ErrorUtil.ERROR_1037);
        }
        int result = relationManager.setRelation(worldId, blockId, nextBlockId, newRelation, isAbsolute);
        rst.put("blockId", blockId);
        rst.put("nextBlockId", nextBlockId);
        rst.put("relation", result);
        return rst;
    }

    @Override
    public UserResponse changeVp(String worldId, String blockId, int value, boolean isAbsolute) {
        UserResponse rst = UserResponse.success();
        characterManager.changeVp(worldId, blockId, value, isAbsolute);
        return rst;
    }

    @Override
    public UserResponse changeHunger(String worldId, String blockId, int value, boolean isAbsolute) {
        UserResponse rst = UserResponse.success();
        characterManager.changeHunger(worldId, blockId, value, isAbsolute);
        return rst;
    }

    @Override
    public UserResponse changeThirst(String worldId, String blockId, int value, boolean isAbsolute) {
        UserResponse rst = UserResponse.success();
        characterManager.changeThirst(worldId, blockId, value, isAbsolute);
        return rst;
    }

    @Override
    public UserResponse changePrecision(String worldId, String blockId, int value, boolean isAbsolute) {
        UserResponse rst = UserResponse.success();
        characterManager.changePrecision(worldId, blockId, value, isAbsolute);
        return rst;
    }

    @Override
    public UserResponse useSkill(String worldId, String blockId, int skillNo, boolean isDown) {
        UserResponse rst = UserResponse.success();
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        Map<String, Block> creatureMap = worldData.getCreatureMap();
        if (!creatureMap.containsKey(blockId)) {
            return UserResponse.error(ErrorUtil.ERROR_1007);
        }
        Map<String, PlayerInfo> playerInfoMap = worldData.getPlayerInfoMap();
        if (!playerInfoMap.containsKey(blockId)) {
            return UserResponse.error(ErrorUtil.ERROR_1007);
        }
        PlayerInfo playerInfo = playerInfoMap.get(blockId);
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_DEAD] != 0
                || playerInfo.getBuff()[BuffConstants.BUFF_CODE_STUNNED] != 0
                || playerInfo.getBuff()[BuffConstants.BUFF_CODE_KNOCKED] != 0) {
            return UserResponse.error(ErrorUtil.ERROR_1043);
        }
        if (null == playerInfo.getSkills() || playerInfo.getSkills().size() <= skillNo) {
            logger.error(ErrorUtil.ERROR_1028 + " skillNo: " + skillNo);
            return UserResponse.error(ErrorUtil.ERROR_1028);
        }
        BagInfo bagInfo = worldData.getBagInfoMap().get(blockId);
        String ammoCode = playerInfo.getSkills().get(skillNo).getAmmoCode();
        if (StringUtils.isNotBlank(ammoCode) && bagInfo.getItems().getOrDefault(ammoCode, 0) == 0) {
            return UserResponse.error(ErrorUtil.ERROR_1040);
        }
        if (SkillConstants.SKILL_CODE_SHOOT_THROW_JUNK == skillNo
                && !itemManager.peekRandomJunk(worldId, blockId).isPresent()) {
            return UserResponse.error(ErrorUtil.ERROR_1040);
        }
        if (isDown) {
            // Skill button is pushed down
            if (playerInfo.getSkills().get(skillNo).getFrame() == 0) {
                if (playerInfo.getSkills().get(skillNo).getSkillMode() == SkillConstants.SKILL_MODE_SEMI_AUTO) {
                    // It must be -1, otherwise it will be triggered automatically 24/03/05
                    playerInfo.getSkills().get(skillNo).setFrame(-1);
                } else if (playerInfo.getSkills().get(skillNo).getSkillMode() == SkillConstants.SKILL_MODE_AUTO) {
                    playerInfo.getSkills().get(skillNo).setFrame(playerInfo.getSkills().get(skillNo).getFrameMax());
                    boolean skillResult = skillManager.executeSkill(worldId, blockId, skillNo);
                    if (skillResult && StringUtils.isNotBlank(ammoCode)) {
                        itemManager.getItem(worldId, blockId, ammoCode, -1, false);
                    }
                    if (skillResult && playerInfo.getSkills().get(skillNo).getSkillCode() == SkillConstants.SKILL_CODE_FISH) {
                        generateNotificationMessage(worldId, blockId, "垂钓一无所获。");
                    }
                } else {
                    logger.warn(ErrorUtil.ERROR_1029 + " skillMode: " + playerInfo.getSkills().get(skillNo).getSkillMode());
                }
            }
        } else {
            // Skill button is released
            if (playerInfo.getSkills().get(skillNo).getSkillMode() == SkillConstants.SKILL_MODE_SEMI_AUTO) {
                if (playerInfo.getSkills().get(skillNo).getFrame() == -1) {
                    playerInfo.getSkills().get(skillNo).setFrame(playerInfo.getSkills().get(skillNo).getFrameMax());
                    boolean skillResult = skillManager.executeSkill(worldId, blockId, skillNo);
                    if (skillResult && StringUtils.isNotBlank(ammoCode)) {
                        itemManager.getItem(worldId, blockId, ammoCode, -1, false);
                    }
                    if (skillResult && playerInfo.getSkills().get(skillNo).getSkillCode() == SkillConstants.SKILL_CODE_FISH) {
                        generateNotificationMessage(worldId, blockId, "垂钓一无所获。");
                    }
                }
            } else if (playerInfo.getSkills().get(skillNo).getSkillMode() == SkillConstants.SKILL_MODE_AUTO) {
                // Nothing
            } else {
                logger.warn(ErrorUtil.ERROR_1029 + " skillMode: " + playerInfo.getSkills().get(skillNo).getSkillMode());
            }

        }
        return rst;
    }

    @Override
    public String findTopBossBlockId(String worldId, final String blockId) {
        return relationManager.findTopBossBlockId(worldId, blockId);
    }

    @Override
    public UserResponse setMember(String worldId, String blockId, String blockId1, String blockId2, boolean isNotified) {
        UserResponse rst = UserResponse.success();
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        if (!worldData.getCreatureMap().containsKey(blockId)
                || !worldData.getPlayerInfoMap().containsKey(blockId)) {
            return UserResponse.error(ErrorUtil.ERROR_1007);
        }
        int result = relationManager.setMember(worldId, blockId, blockId1, blockId2);
        if (isNotified) {
            switch (result) {
                case 0: // submitted
                    generateNotificationMessage(worldId, blockId, "你向" + worldData.getPlayerInfoMap().get(blockId2).getNickname()
                            + "屈从了，自此为其效忠。");
                    break;
                case 1: // self-styled
                    generateNotificationMessage(worldId, blockId, "你自立了，自此不为任何人效忠。");
                    break;
                case 2: // cyclic
                    generateNotificationMessage(worldId, blockId, worldData.getPlayerInfoMap().get(blockId2).getNickname()
                            + "是你的下级，你不可以为其效忠。");
                    break;
                case 3: // relation rejected
                    generateNotificationMessage(worldId, blockId, worldData.getPlayerInfoMap().get(blockId2).getNickname()
                            + "经过短暂思考，认为你不可以为其效忠。");
                    break;
                case 4: // not subordinate
                    generateNotificationMessage(worldId, blockId, "你无法驱逐" + worldData.getPlayerInfoMap().get(blockId1).getNickname()
                            + "，这不是你的直属下级。");
                    break;
                case 5: // dismissed
                    generateNotificationMessage(worldId, blockId, "你驱逐了" + worldData.getPlayerInfoMap().get(blockId1).getNickname()
                            + "，对你的效忠就此终止。");
                    break;
            }
        }
        if (result == 2 || result == 3 || result == 4) {
            return UserResponse.error(ErrorUtil.ERROR_1033);
        }
        return rst;
    }

    @Override
    public UserResponse addDrop(String worldId, String blockId, String itemNo, int amount) {
        UserResponse rst = UserResponse.success();
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        Map<String, Block> creatureMap = worldData.getCreatureMap();
        if (!creatureMap.containsKey(blockId)) {
            return UserResponse.error(ErrorUtil.ERROR_1007);
        }
        Block player = creatureMap.get(blockId);
        sceneManager.addDropBlock(worldId, player.getWorldCoordinate(), new AbstractMap.SimpleEntry<>(itemNo, amount));
        return rst;
    }

    @Override
    public UserResponse useDrop(String worldId, String blockId, String dropId) {
        UserResponse rst = UserResponse.success();
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        if (worldData.getDropMap().containsKey(dropId)) {
            Map.Entry<String, Integer> drop = worldData.getDropMap().get(dropId);
            itemManager.getItem(worldId, blockId, drop.getKey(), drop.getValue(), true);
        } else {
            logger.warn(String.valueOf(ErrorUtil.ERROR_1030));
            return UserResponse.error(ErrorUtil.ERROR_1030);
        }
        if (worldData.getBlockMap().containsKey(dropId)) {
            Block dropBlock = worldData.getBlockMap().get(dropId);
            sceneManager.removeBlock(worldId, dropBlock, false);
        } else {
            logger.warn(String.valueOf(ErrorUtil.ERROR_1030));
            return UserResponse.error(ErrorUtil.ERROR_1030);
        }
        return rst;
    }

    @Override
    public UserResponse knockPlayer(String worldId, String blockId) {
        UserResponse rst = UserResponse.success();
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        if (!worldData.getCreatureMap().containsKey(blockId)
                || !worldData.getPlayerInfoMap().containsKey(blockId)) {
            return UserResponse.error(ErrorUtil.ERROR_1007);
        }
        PlayerInfo playerInfo = worldData.getPlayerInfoMap().get(blockId);
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_INVINCIBLE] != 0) {
            return UserResponse.error(ErrorUtil.ERROR_1036);
        }
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_KNOCKED] != 0) {
            return UserResponse.error(ErrorUtil.ERROR_1043);
        }
        combatManager.knockPlayer(worldId, blockId);
        return rst;
    }

    @Override
    public UserResponse killPlayer(String worldId, String blockId) {
        UserResponse rst = UserResponse.success();
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        if (!worldData.getCreatureMap().containsKey(blockId)
                || !worldData.getPlayerInfoMap().containsKey(blockId)) {
            return UserResponse.error(ErrorUtil.ERROR_1007);
        }
        combatManager.killPlayer(worldId, blockId);
        return rst;
    }

    @Override
    public UserResponse pullPlayer(String worldId, String fromBlockId, String toBlockId) {
        UserResponse rst = UserResponse.success();
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        if (!worldData.getCreatureMap().containsKey(toBlockId)
                || !worldData.getPlayerInfoMap().containsKey(toBlockId)) {
            return UserResponse.error(ErrorUtil.ERROR_1007);
        }
        combatManager.pullPlayer(worldId, fromBlockId, toBlockId);
        return rst;
    }

    @Override
    public UserResponse revivePlayer(String worldId, String blockId) {
        UserResponse rst = UserResponse.success();
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        if (!worldData.getCreatureMap().containsKey(blockId)
                || !worldData.getPlayerInfoMap().containsKey(blockId)) {
            return UserResponse.error(ErrorUtil.ERROR_1007);
        }
        combatManager.revivePlayer(worldId, blockId);
        return rst;
    }

    @Override
    public UserResponse destroyPlayer(String worldId, String blockId) {
        UserResponse rst = UserResponse.success();
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        if (!worldData.getCreatureMap().containsKey(blockId)
                || !worldData.getPlayerInfoMap().containsKey(blockId)) {
            return UserResponse.error(ErrorUtil.ERROR_1007);
        }
        characterManager.destroyPlayer(worldId, blockId);
        return rst;
    }

    @Override
    public UserResponse updateSkillsByTool(String worldId, String blockId) {
        UserResponse rst = UserResponse.success();
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        if (!worldData.getCreatureMap().containsKey(blockId)
                || !worldData.getPlayerInfoMap().containsKey(blockId)) {
            return UserResponse.error(ErrorUtil.ERROR_1007);
        }
        characterManager.updateSkillsByTool(worldId, blockId);
        return rst;
    }

    @Override
    public boolean validateActiveness(final String worldId, final String id) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        Map<String, Block> creatureMap = worldData.getCreatureMap();
        if (!creatureMap.containsKey(id)) {
            logger.warn(String.valueOf(ErrorUtil.ERROR_1007));
            return false;
        }
        Block block = creatureMap.get(id);
        if (block.getBlockInfo().getType() != BlockConstants.BLOCK_TYPE_PLAYER) {
            return false;
        }
        if (!worldData.getCreatureMap().containsKey(id) || !worldData.getPlayerInfoMap().containsKey(id)
                || !worldData.getOnlineMap().containsKey(id)) {
            return false;
        }
        PlayerInfo playerInfo = worldData.getPlayerInfoMap().get(id);
        return playerInfo.getPlayerStatus() == GamePalConstants.PLAYER_STATUS_RUNNING
                && playerInfo.getBuff()[BuffConstants.BUFF_CODE_DEAD] == 0;
    }

    @Override
    public String toReadableString(Block player, PlayerInfo playerInfo) {
        JSONObject rst = toReadableJson(playerInfo);
        rst.put("ID", player.getBlockInfo().getId());
        rst.put("生命值", player.getBlockInfo().getHp() + "/" + player.getBlockInfo().getHpMax());
        String str = JSON.toJSONString(rst.toString());
        return str.substring(1, str.length() - 1);
    }

    @Override
    public String toReadableString(PlayerInfo playerInfo) {
        String str = JSON.toJSONString(toReadableJson(playerInfo).toString());
        return str.substring(1, str.length() - 1);
    }

    private JSONObject toReadableJson(PlayerInfo playerInfo) {
        JSONObject rst = new JSONObject();
        switch (playerInfo.getPlayerType()) {
            case GamePalConstants.PLAYER_TYPE_HUMAN:
                rst.put("玩家类型", "真人");
                break;
            case GamePalConstants.PLAYER_TYPE_NPC:
                rst.put("玩家类型", "人工智能");
                break;
        }
        switch (playerInfo.getPlayerStatus()) {
            case GamePalConstants.PLAYER_STATUS_INIT:
                rst.put("玩家状态", "未初始化");
                break;
            case GamePalConstants.PLAYER_STATUS_RUNNING:
                rst.put("玩家状态", "正常");
                break;
        }
        // TODO 头像
        rst.put("名", playerInfo.getFirstName());
        rst.put("姓", playerInfo.getLastName());
        rst.put("昵称", playerInfo.getNickname());
        rst.put("姓名背景色字符串", playerInfo.getNameColor());
        switch (playerInfo.getCreatureType()) {
            case CreatureConstants.CREATURE_TYPE_HUMAN:
                rst.put("生物类型", "人类");
                rst.put("肤色（从0到100代表白种-亚裔-拉丁-非裔）", playerInfo.getSkinColor());
                break;
            case CreatureConstants.CREATURE_TYPE_ANIMAL:
                switch (playerInfo.getSkinColor()) {
                    case 1:
                        rst.put("生物类型", "英短和折耳混血猫-香香软软的小泡芙");
                        break;
                    case 2:
                        rst.put("生物类型", "青蛙");
                        break;
                    case 3:
                        rst.put("生物类型", "猴子");
                        break;
                    case 4:
                        rst.put("生物类型", "浣熊");
                        break;
                    case 5:
                        rst.put("生物类型", "鸡");
                        break;
                    case 6:
                        rst.put("生物类型", "牛");
                        break;
                    case 7:
                        rst.put("生物类型", "狐狸");
                        break;
                    case 8:
                        rst.put("生物类型", "北极熊");
                        break;
                    case 9:
                        rst.put("生物类型", "绵羊");
                        break;
                    case 10:
                        rst.put("生物类型", "老虎");
                        break;
                    case 11:
                        rst.put("生物类型", "猫");
                        break;
                    case 12:
                        rst.put("生物类型", "狗");
                        break;
                    case 13:
                        rst.put("生物类型", "狼");
                        break;
                    case 14:
                        rst.put("生物类型", "野猪");
                        break;
                    case 15:
                        rst.put("生物类型", "马");
                        break;
                    default:
                        rst.put("生物类型", "动物");
                        break;
                }
                break;
        }
        switch (playerInfo.getGender()) {
            case CreatureConstants.GENDER_MALE:
                rst.put("性别", "男");
                break;
            case CreatureConstants.GENDER_FEMALE:
                rst.put("性别", "女");
                break;
        }
        // TODO 人体细节参数
        String buffStr = "";
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_DEAD] != 0) {
            buffStr += "死亡 ";
        }
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_STUNNED] != 0) {
            buffStr += "昏迷 ";
        }
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_BLEEDING] != 0) {
            buffStr += "流血 ";
        }
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_SICK] != 0) {
            buffStr += "疾病 ";
        }
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_FRACTURED] != 0) {
            buffStr += "骨折 ";
        }
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_HUNGRY] != 0) {
            buffStr += "饥饿 ";
        }
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_THIRSTY] != 0) {
            buffStr += "口渴 ";
        }
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_FATIGUED] != 0) {
            buffStr += "疲惫 ";
        }
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_BLIND] != 0) {
            buffStr += "失明 ";
        }
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_INVINCIBLE] != 0) {
            buffStr += "无敌 ";
        }
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_ONE_HIT] != 0) {
            buffStr += "一击 ";
        }
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_REALISTIC] != 0) {
            buffStr += "写实 ";
        }
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_TROPHY] != 0) {
            buffStr += "掉落 ";
        }
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_BLOCKED] != 0) {
            buffStr += "格挡 ";
        }
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_HAPPY] != 0) {
            buffStr += "愉悦 ";
        }
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_SAD] != 0) {
            buffStr += "沮丧 ";
        }
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_RECOVERING] != 0) {
            buffStr += "康复 ";
        }
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_OVERWEIGHTED] != 0) {
            buffStr += "超重 ";
        }
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_KNOCKED] != 0) {
            buffStr += "濒死 ";
        }
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_REVIVED] != 0) {
            buffStr += "急救 ";
        }
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_DIVING] != 0) {
            buffStr += "潜水 ";
        }
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_DROWNING] != 0) {
            buffStr += "溺水 ";
        }
        rst.put("buff", buffStr);
        // TODO skills, perception
        rst.put("活力值", playerInfo.getVp() + "/" + playerInfo.getVpMax());
        rst.put("饮食值", playerInfo.getHunger() + "/" + playerInfo.getHungerMax());
        rst.put("饮水值", playerInfo.getThirst() + "/" + playerInfo.getThirstMax());
        rst.put("精准度", playerInfo.getPrecision() + "/" + playerInfo.getPrecisionMax());
        rst.put("等级", playerInfo.getLevel());
        rst.put("经验", playerInfo.getExp() + "/" + playerInfo.getExpMax());
        rst.put("金钱", playerInfo.getMoney());
        StringBuilder toolsStr = new StringBuilder();
        for (String toolCode : playerInfo.getTools()) {
            Item tool = staticDataRegistry.getItemMap().get(toolCode);
            toolsStr.append(tool.getName());
            toolsStr.append(" ");
        }
        rst.put("工具", toolsStr.toString());
        StringBuilder outfitsStr = new StringBuilder();
        for (String outfitCode : playerInfo.getOutfits()) {
            Item outfit = staticDataRegistry.getItemMap().get(outfitCode);
            outfitsStr.append(outfit.getName());
            outfitsStr.append(" ");
        }
        rst.put("服装", outfitsStr.toString());
        Optional.ofNullable(playerInfo.getBossBlockId())
                .filter(StringUtils::isNotBlank)
                .map(bossBlockId -> {
                    String wId = null;
                    for (Map.Entry<String, WorldDataRegistry.WorldData> e : worldDataRegistry.getWorlds().entrySet()) {
                        if (e.getValue().getCreatureMap().containsKey(bossBlockId)) { wId = e.getKey(); break; }
                    }
                    return wId == null ? null : worldDataRegistry.getWorldData(wId).getPlayerInfoMap().get(playerInfo.getBossBlockId());
                })
                .map(PlayerInfo::getNickname)
                .ifPresent(bossNickName -> {
                    rst.put("直属上级ID", playerInfo.getBossBlockId());
                    rst.put("直属上级昵称", bossNickName);
                });
        Optional.ofNullable(playerInfo.getTopBossBlockId())
                .filter(StringUtils::isNotBlank)
                .map(topBossBlockId -> {
                    String wId = null;
                    for (Map.Entry<String, WorldDataRegistry.WorldData> e : worldDataRegistry.getWorlds().entrySet()) {
                        if (e.getValue().getCreatureMap().containsKey(topBossBlockId)) { wId = e.getKey(); break; }
                    }
                    return wId == null ? null : worldDataRegistry.getWorldData(wId).getPlayerInfoMap().get(playerInfo.getTopBossBlockId());
                })
                .map(PlayerInfo::getNickname)
                .ifPresent(topBossNickName -> {
                    rst.put("最高上级ID", playerInfo.getTopBossBlockId());
                    rst.put("最高上级昵称", topBossNickName);
                });
        StringBuilder missionStr = new StringBuilder();
        for (MissionInfo missionInfo : playerInfo.getMissions()) {
            switch (missionInfo.getStatus()) {
                case MissionConstants.MISSION_STATUS_INITIATED:
                    missionStr.append("[进行中]");
                    break;
                case MissionConstants.MISSION_STATUS_COMPLETED:
                    missionStr.append("[已完成]");
                    break;
            }
            missionStr.append(missionInfo.getContent());
            missionStr.append(" ");
        }
        rst.put("任务", missionStr.toString());
        return rst;
    }
}
