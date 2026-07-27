package com.github.ltprc.gamepal.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.github.ltprc.gamepal.config.BlockConstants;
import com.github.ltprc.gamepal.config.BuffConstants;
import com.github.ltprc.gamepal.config.CreatureConstants;
import com.github.ltprc.gamepal.config.FlagConstants;
import com.github.ltprc.gamepal.config.GamePalConstants;
import com.github.ltprc.gamepal.config.MessageConstants;
import com.github.ltprc.gamepal.config.MissionConstants;
import com.github.ltprc.gamepal.config.MovementConstants;
import com.github.ltprc.gamepal.config.SkillConstants;
import com.github.ltprc.gamepal.factory.BlockFactory;
import com.github.ltprc.gamepal.factory.CreatureFactory;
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
import com.github.ltprc.gamepal.model.creature.ControlInfo;
import com.github.ltprc.gamepal.model.message.Message;
import com.github.ltprc.gamepal.model.creature.BagInfo;
import com.github.ltprc.gamepal.model.creature.MissionInfo;
import com.github.ltprc.gamepal.model.creature.NpcBrain;
import com.github.ltprc.gamepal.model.creature.PlayerInfo;
import com.github.ltprc.gamepal.model.creature.Skill;
import com.github.ltprc.gamepal.model.item.Item;
import com.github.ltprc.gamepal.model.item.Junk;
import com.github.ltprc.gamepal.model.item.Tool;
import com.github.ltprc.gamepal.model.map.block.Block;
import com.github.ltprc.gamepal.model.map.block.BlockInfo;
import com.github.ltprc.gamepal.model.map.block.MovementInfo;
import com.github.ltprc.gamepal.model.map.coordinate.Coordinate;
import com.github.ltprc.gamepal.model.map.coordinate.IntegerCoordinate;
import com.github.ltprc.gamepal.model.map.coordinate.WorldCoordinate;
import com.github.ltprc.gamepal.model.map.region.Region;
import com.github.ltprc.gamepal.model.map.structure.Structure;
import com.github.ltprc.gamepal.model.map.world.GameWorld;
import com.github.ltprc.gamepal.service.MessageService;
import com.github.ltprc.gamepal.service.PlayerService;
import com.github.ltprc.gamepal.service.UserService;
import com.github.ltprc.gamepal.service.WorldService;
import com.github.ltprc.gamepal.util.BlockUtil;
import com.github.ltprc.gamepal.util.ContentUtil;
import com.github.ltprc.gamepal.util.ErrorUtil;
import com.github.ltprc.gamepal.util.SkillUtil;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.AbstractMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PlayerServiceImpl implements PlayerService {

    private static final Log logger = LogFactory.getLog(PlayerServiceImpl.class);
    private static final Random random = new Random();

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

    @Override
    public ResponseEntity<String> updatePlayerInfoCharacter(String userCode, JSONObject req) {
        JSONObject rst = ContentUtil.generateRst();
        GameWorld world = userService.getWorldByUserCode(userCode);
        if (null == world) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1016));
        }
        Map<String, Block> creatureMap = world.getCreatureMap();
        if (!creatureMap.containsKey(userCode)) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1007));
        }
        Map<String, PlayerInfo> playerInfoMap = world.getPlayerInfoMap();
        if (!playerInfoMap.containsKey(userCode)) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1007));
        }
        Block player = creatureMap.get(userCode);
        PlayerInfo playerInfo = playerInfoMap.get(userCode);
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
        return ResponseEntity.ok().body(rst.toString());
    }

    @Override
    public ResponseEntity<String> generateNotificationMessage(String userCode, String content) {
        GameWorld world = userService.getWorldByUserCode(userCode);
        if (null == world) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1016));
        }
        Map<String, Block> creatureMap = world.getCreatureMap();
        if (!creatureMap.containsKey(userCode)) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1007));
        }
        Map<String, PlayerInfo> playerInfoMap = world.getPlayerInfoMap();
        if (!playerInfoMap.containsKey(userCode)) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1007));
        }
        Block player = creatureMap.get(userCode);
        PlayerInfo playerInfo = playerInfoMap.get(userCode);
        // Only human can receive message 24/09/30
        if (playerInfo.getPlayerType() != GamePalConstants.PLAYER_TYPE_HUMAN) {
            return ResponseEntity.ok().body(JSON.toJSONString(ErrorUtil.ERROR_1039));
        }
        Message message = new Message();
        message.setType(MessageConstants.MESSAGE_TYPE_PRINTED);
        message.setScope(MessageConstants.SCOPE_SELF);
        message.setFromUserCode(userCode);
        message.setToUserCode(userCode);
        message.setContent(content);
        return messageService.collectMessage(userCode, message);
    }

    @Override
    public Map<String, Integer> getRelationMapByUserCode(String userCode) {
        GameWorld world = userService.getWorldByUserCode(userCode);
        if (null == world) {
            logger.error(ErrorUtil.ERROR_1016 + " userCode: " + userCode);
            return new ConcurrentHashMap<>();
        }
        return relationManager.getRelationMap(world, userCode);
    }

    /**
     * Only human player has relation records
     * @param userCode
     * @param nextUserCode
     * @param newRelation
     * @param isAbsolute
     * @return :
     */
    @Override
    public ResponseEntity<String> setRelation(String userCode, String nextUserCode, int newRelation, boolean isAbsolute,
                                              boolean isNotified) {
        JSONObject rst = ContentUtil.generateRst();
        if (userService.getWorldByUserCode(userCode) != userService.getWorldByUserCode(nextUserCode)) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1017));
        }
        GameWorld world = userService.getWorldByUserCode(userCode);
        if (null == world || !world.getCreatureMap().containsKey(userCode)
                || !world.getCreatureMap().containsKey(nextUserCode)
                || !world.getPlayerInfoMap().containsKey(userCode)
                || !world.getPlayerInfoMap().containsKey(nextUserCode)) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1007));
        }
        Map<String, PlayerInfo> playerInfoMap = world.getPlayerInfoMap();
        if ((GamePalConstants.PLAYER_TYPE_HUMAN != playerInfoMap.get(userCode).getPlayerType()
                && CreatureConstants.CREATURE_TYPE_HUMAN != playerInfoMap.get(userCode).getCreatureType())
                || (GamePalConstants.PLAYER_TYPE_HUMAN != playerInfoMap.get(nextUserCode).getPlayerType()
                && CreatureConstants.CREATURE_TYPE_HUMAN != playerInfoMap.get(nextUserCode).getCreatureType())) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1037));
        }
        int result = relationManager.setRelation(world, userCode, nextUserCode, newRelation, isAbsolute);
        rst.put("userCode", userCode);
        rst.put("nextUserCode", nextUserCode);
        rst.put("relation", result);
        return ResponseEntity.ok().body(rst.toString());
    }

    @Override
    public ResponseEntity<String> changeVp(String userCode, int value, boolean isAbsolute) {
        JSONObject rst = ContentUtil.generateRst();
        GameWorld world = userService.getWorldByUserCode(userCode);
        if (null == world || !world.getCreatureMap().containsKey(userCode)
                || !world.getPlayerInfoMap().containsKey(userCode)) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1016));
        }
        characterManager.changeVp(world, userCode, value, isAbsolute);
        return ResponseEntity.ok().body(rst.toString());
    }

    @Override
    public ResponseEntity<String> changeHunger(String userCode, int value, boolean isAbsolute) {
        JSONObject rst = ContentUtil.generateRst();
        GameWorld world = userService.getWorldByUserCode(userCode);
        if (null == world || !world.getCreatureMap().containsKey(userCode)
                || !world.getPlayerInfoMap().containsKey(userCode)) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1016));
        }
        characterManager.changeHunger(world, userCode, value, isAbsolute);
        return ResponseEntity.ok().body(rst.toString());
    }

    @Override
    public ResponseEntity<String> changeThirst(String userCode, int value, boolean isAbsolute) {
        JSONObject rst = ContentUtil.generateRst();
        GameWorld world = userService.getWorldByUserCode(userCode);
        if (null == world || !world.getCreatureMap().containsKey(userCode)
                || !world.getPlayerInfoMap().containsKey(userCode)) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1016));
        }
        characterManager.changeThirst(world, userCode, value, isAbsolute);
        return ResponseEntity.ok().body(rst.toString());
    }

    @Override
    public ResponseEntity<String> changePrecision(String userCode, int value, boolean isAbsolute) {
        JSONObject rst = ContentUtil.generateRst();
        GameWorld world = userService.getWorldByUserCode(userCode);
        if (null == world || !world.getCreatureMap().containsKey(userCode)
                || !world.getPlayerInfoMap().containsKey(userCode)) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1016));
        }
        characterManager.changePrecision(world, userCode, value, isAbsolute);
        return ResponseEntity.ok().body(rst.toString());
    }

    @Override
    public ResponseEntity<String> useSkill(String userCode, int skillNo, boolean isDown) {
        JSONObject rst = ContentUtil.generateRst();
        GameWorld world = userService.getWorldByUserCode(userCode);
        if (null == world) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1016));
        }
        Map<String, Block> creatureMap = world.getCreatureMap();
        if (!creatureMap.containsKey(userCode)) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1007));
        }
        Map<String, PlayerInfo> playerInfoMap = world.getPlayerInfoMap();
        if (!playerInfoMap.containsKey(userCode)) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1007));
        }
        PlayerInfo playerInfo = playerInfoMap.get(userCode);
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_DEAD] != 0
                || playerInfo.getBuff()[BuffConstants.BUFF_CODE_STUNNED] != 0
                || playerInfo.getBuff()[BuffConstants.BUFF_CODE_KNOCKED] != 0) {
            return ResponseEntity.ok().body(JSON.toJSONString(ErrorUtil.ERROR_1043));
        }
        if (null == playerInfo.getSkills() || playerInfo.getSkills().size() <= skillNo) {
            logger.error(ErrorUtil.ERROR_1028 + " skillNo: " + skillNo);
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1028));
        }
        BagInfo bagInfo = world.getBagInfoMap().get(userCode);
        String ammoCode = playerInfo.getSkills().get(skillNo).getAmmoCode();
        if (StringUtils.isNotBlank(ammoCode) && bagInfo.getItems().getOrDefault(ammoCode, 0) == 0) {
            return ResponseEntity.ok().body(JSON.toJSONString(ErrorUtil.ERROR_1040));
        }
        if (SkillConstants.SKILL_CODE_SHOOT_THROW_JUNK == skillNo
                && !itemManager.peekRandomJunk(world, userCode).isPresent()) {
            return ResponseEntity.ok().body(JSON.toJSONString(ErrorUtil.ERROR_1040));
        }
        if (isDown) {
            // Skill button is pushed down
            if (playerInfo.getSkills().get(skillNo).getFrame() == 0) {
                if (playerInfo.getSkills().get(skillNo).getSkillMode() == SkillConstants.SKILL_MODE_SEMI_AUTO) {
                    // It must be -1, otherwise it will be triggered automatically 24/03/05
                    playerInfo.getSkills().get(skillNo).setFrame(-1);
                } else if (playerInfo.getSkills().get(skillNo).getSkillMode() == SkillConstants.SKILL_MODE_AUTO) {
                    playerInfo.getSkills().get(skillNo).setFrame(playerInfo.getSkills().get(skillNo).getFrameMax());
                    boolean skillResult = skillManager.executeSkill(world, userCode, skillNo);
                    if (skillResult && StringUtils.isNotBlank(ammoCode)) {
                        itemManager.getItem(world, userCode, ammoCode, -1, false);
                    }
                    if (skillResult && playerInfo.getSkills().get(skillNo).getSkillCode() == SkillConstants.SKILL_CODE_FISH) {
                        generateNotificationMessage(userCode, "垂钓一无所获。");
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
                    boolean skillResult = skillManager.executeSkill(world, userCode, skillNo);
                    if (skillResult && StringUtils.isNotBlank(ammoCode)) {
                        itemManager.getItem(world, userCode, ammoCode, -1, false);
                    }
                    if (skillResult && playerInfo.getSkills().get(skillNo).getSkillCode() == SkillConstants.SKILL_CODE_FISH) {
                        generateNotificationMessage(userCode, "垂钓一无所获。");
                    }
                }
            } else if (playerInfo.getSkills().get(skillNo).getSkillMode() == SkillConstants.SKILL_MODE_AUTO) {
                // Nothing
            } else {
                logger.warn(ErrorUtil.ERROR_1029 + " skillMode: " + playerInfo.getSkills().get(skillNo).getSkillMode());
            }

        }
        return ResponseEntity.ok().body(rst.toString());
    }

    @Override
    public String findTopBossId(final String userCode) {
        GameWorld world = userService.getWorldByUserCode(userCode);
        if (null == world) {
            logger.error(String.valueOf(ErrorUtil.ERROR_1016));
            return userCode;
        }
        return relationManager.findTopBossId(world, userCode);
    }

    @Override
    public ResponseEntity<String> setMember(String userCode, String userCode1, String userCode2, boolean isNotified) {
        JSONObject rst = ContentUtil.generateRst();
        GameWorld world = userService.getWorldByUserCode(userCode1);
        if (null == world || !world.getCreatureMap().containsKey(userCode)
                || !world.getPlayerInfoMap().containsKey(userCode)) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1007));
        }
        Map<String, PlayerInfo> playerInfoMap = world.getPlayerInfoMap();
        if (userCode.equals(userCode1) && !StringUtils.isBlank(userCode2)
                && !world.getCreatureMap().containsKey(userCode2)) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1007));
        }
        int result = relationManager.setMember(world, userCode, userCode1, userCode2);
        if (isNotified) {
            switch (result) {
                case 0: // submitted
                    generateNotificationMessage(userCode, "你向" + playerInfoMap.get(userCode2).getNickname()
                            + "屈从了，自此为其效忠。");
                    break;
                case 1: // self-styled
                    generateNotificationMessage(userCode, "你自立了，自此不为任何人效忠。");
                    break;
                case 2: // cyclic
                    generateNotificationMessage(userCode, playerInfoMap.get(userCode2).getNickname()
                            + "是你的下级，你不可以为其效忠。");
                    break;
                case 3: // relation rejected
                    generateNotificationMessage(userCode, playerInfoMap.get(userCode2).getNickname()
                            + "经过短暂思考，认为你不可以为其效忠。");
                    break;
                case 4: // not subordinate
                    generateNotificationMessage(userCode, "你无法驱逐" + playerInfoMap.get(userCode1).getNickname()
                            + "，这不是你的直属下级。");
                    break;
                case 5: // dismissed
                    generateNotificationMessage(userCode, "你驱逐了" + playerInfoMap.get(userCode1).getNickname()
                            + "，对你的效忠就此终止。");
                    break;
            }
        }
        if (result == 2 || result == 3 || result == 4) {
            return ResponseEntity.ok().body(JSON.toJSONString(ErrorUtil.ERROR_1033));
        }
        return ResponseEntity.ok().body(rst.toString());
    }

    @Override
    public ResponseEntity<String> addDrop(String userCode, String itemNo, int amount) {
        JSONObject rst = ContentUtil.generateRst();
        GameWorld world = userService.getWorldByUserCode(userCode);
        if (null == world) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1016));
        }
        Map<String, Block> creatureMap = world.getCreatureMap();
        if (!creatureMap.containsKey(userCode)) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1007));
        }
        Block player = creatureMap.get(userCode);
        sceneManager.addDropBlock(world, player.getWorldCoordinate(), new AbstractMap.SimpleEntry<>(itemNo, amount));
        return ResponseEntity.ok().body(rst.toString());
    }

    @Override
    public ResponseEntity<String> useDrop(String userCode, String dropId) {
        JSONObject rst = ContentUtil.generateRst();
        GameWorld world = userService.getWorldByUserCode(userCode);
        if (null == world) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1016));
        }
        if (world.getDropMap().containsKey(dropId)) {
            Map.Entry<String, Integer> drop = world.getDropMap().get(dropId);
            itemManager.getItem(world, userCode, drop.getKey(), drop.getValue(), true);
        } else {
            logger.warn(String.valueOf(ErrorUtil.ERROR_1030));
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1030));
        }
        if (world.getBlockMap().containsKey(dropId)) {
            Block dropBlock = world.getBlockMap().get(dropId);
            sceneManager.removeBlock(world, dropBlock, false);
        } else {
            logger.warn(String.valueOf(ErrorUtil.ERROR_1030));
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1030));
        }
        return ResponseEntity.ok().body(rst.toString());
    }

    @Override
    public ResponseEntity<String> knockPlayer(String userCode) {
        JSONObject rst = ContentUtil.generateRst();
        GameWorld world = userService.getWorldByUserCode(userCode);
        if (null == world || !world.getCreatureMap().containsKey(userCode)
                || !world.getPlayerInfoMap().containsKey(userCode)) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1007));
        }
        PlayerInfo playerInfo = world.getPlayerInfoMap().get(userCode);
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_INVINCIBLE] != 0) {
            return ResponseEntity.ok().body(JSON.toJSONString(ErrorUtil.ERROR_1036));
        }
        if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_KNOCKED] != 0) {
            return ResponseEntity.ok().body(JSON.toJSONString(ErrorUtil.ERROR_1043));
        }
        combatManager.knockPlayer(world, userCode);
        return ResponseEntity.ok().body(rst.toString());
    }

    @Override
    public ResponseEntity<String> killPlayer(String userCode) {
        JSONObject rst = ContentUtil.generateRst();
        GameWorld world = userService.getWorldByUserCode(userCode);
        if (null == world || !world.getCreatureMap().containsKey(userCode)
                || !world.getPlayerInfoMap().containsKey(userCode)) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1007));
        }
        combatManager.killPlayer(world, userCode);
        return ResponseEntity.ok().body(rst.toString());
    }

    @Override
    public ResponseEntity<String> pullPlayer(String fromUserCode, String toUserCode) {
        JSONObject rst = ContentUtil.generateRst();
        GameWorld world = userService.getWorldByUserCode(toUserCode);
        if (null == world || !world.getCreatureMap().containsKey(toUserCode)
                || !world.getPlayerInfoMap().containsKey(toUserCode)) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1007));
        }
        combatManager.pullPlayer(world, fromUserCode, toUserCode);
        return ResponseEntity.ok().body(rst.toString());
    }

    @Override
    public ResponseEntity<String> revivePlayer(String userCode) {
        JSONObject rst = ContentUtil.generateRst();
        GameWorld world = userService.getWorldByUserCode(userCode);
        if (null == world || !world.getCreatureMap().containsKey(userCode)
                || !world.getPlayerInfoMap().containsKey(userCode)) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1007));
        }
        combatManager.revivePlayer(world, userCode);
        return ResponseEntity.ok().body(rst.toString());
    }

    @Override
    public ResponseEntity<String> addPlayerTrophy(String userCode, boolean hasTrophy) {
        JSONObject rst = ContentUtil.generateRst();
        GameWorld world = userService.getWorldByUserCode(userCode);
        if (null == world || !world.getCreatureMap().containsKey(userCode)
                || !world.getPlayerInfoMap().containsKey(userCode)) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1007));
        }
        combatManager.addPlayerTrophy(world, userCode, hasTrophy);
        return ResponseEntity.ok().body(rst.toString());
    }

    @Override
    public ResponseEntity<String> destroyPlayer(String userCode) {
        JSONObject rst = ContentUtil.generateRst();
        GameWorld world = userService.getWorldByUserCode(userCode);
        if (null == world || !world.getCreatureMap().containsKey(userCode)
                || !world.getPlayerInfoMap().containsKey(userCode)) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1007));
        }
        characterManager.destroyPlayer(world, userCode);
        return ResponseEntity.ok().body(rst.toString());
    }

    @Override
    public ResponseEntity<String> addExp(String userCode, int expVal) {
        JSONObject rst = ContentUtil.generateRst();
        GameWorld world = userService.getWorldByUserCode(userCode);
        if (null == world || !world.getCreatureMap().containsKey(userCode)
                || !world.getPlayerInfoMap().containsKey(userCode)) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1007));
        }
        characterManager.addExp(world, userCode, expVal);
        return ResponseEntity.ok().body(rst.toString());
    }

    @Override
    public ResponseEntity<String> updateSkillsByTool(String userCode) {
        JSONObject rst = ContentUtil.generateRst();
        GameWorld world = userService.getWorldByUserCode(userCode);
        if (null == world || !world.getCreatureMap().containsKey(userCode)
                || !world.getPlayerInfoMap().containsKey(userCode)) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1007));
        }
        characterManager.updateSkillsByTool(world, userCode);
        return ResponseEntity.ok().body(rst.toString());
    }

    @Override
    public boolean validateActiveness(final GameWorld world, final String id) {
        Map<String, Block> creatureMap = world.getCreatureMap();
        if (!creatureMap.containsKey(id)) {
            logger.warn(String.valueOf(ErrorUtil.ERROR_1007));
            return false;
        }
        Block block = creatureMap.get(id);
        if (block.getBlockInfo().getType() != BlockConstants.BLOCK_TYPE_PLAYER) {
            return false;
        }
        if (!world.getCreatureMap().containsKey(id) || !world.getPlayerInfoMap().containsKey(id)
                || !world.getOnlineMap().containsKey(id)) {
            return false;
        }
        PlayerInfo playerInfo = world.getPlayerInfoMap().get(id);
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
                rst.put("玩家类型", "正常");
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
            Item tool = worldService.getItemMap().get(toolCode);
            toolsStr.append(tool.getName());
            toolsStr.append(" ");
        }
        rst.put("工具", toolsStr.toString());
        StringBuilder outfitsStr = new StringBuilder();
        for (String outfitCode : playerInfo.getOutfits()) {
            Item outfit = worldService.getItemMap().get(outfitCode);
            outfitsStr.append(outfit.getName());
            outfitsStr.append(" ");
        }
        rst.put("服装", outfitsStr.toString());
        Optional.ofNullable(playerInfo.getBossId())
                .filter(StringUtils::isNotBlank)
                .map(bossId -> userService.getWorldByUserCode(bossId))
                .map(world -> world.getPlayerInfoMap().get(playerInfo.getBossId()))
                .map(PlayerInfo::getNickname)
                .ifPresent(bossNickName -> {
                    rst.put("直属上级ID", playerInfo.getBossId());
                    rst.put("直属上级昵称", bossNickName);
                });
        Optional.ofNullable(playerInfo.getTopBossId())
                .filter(StringUtils::isNotBlank)
                .map(topBossId -> userService.getWorldByUserCode(topBossId))
                .map(world -> world.getPlayerInfoMap().get(playerInfo.getTopBossId()))
                .map(PlayerInfo::getNickname)
                .ifPresent(topBossNickName -> {
                    rst.put("最高上级ID", playerInfo.getTopBossId());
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
