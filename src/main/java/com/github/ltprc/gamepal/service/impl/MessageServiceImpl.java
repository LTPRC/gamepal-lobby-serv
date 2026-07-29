package com.github.ltprc.gamepal.service.impl;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.stream.IntStream;

import com.github.ltprc.gamepal.config.BlockConstants;
import com.github.ltprc.gamepal.config.CreatureConstants;
import com.github.ltprc.gamepal.config.GamePalConstants;
import com.github.ltprc.gamepal.config.MessageConstants;
import com.github.ltprc.gamepal.dto.UserResponse;
import com.github.ltprc.gamepal.dto.SendMessageRequest;
import com.github.ltprc.gamepal.manager.CommandManager;
import com.github.ltprc.gamepal.manager.SceneManager;
import com.github.ltprc.gamepal.model.external.QwenResponse;
import com.github.ltprc.gamepal.model.creature.PlayerInfo;
import com.github.ltprc.gamepal.model.map.block.Block;
import com.github.ltprc.gamepal.model.map.coordinate.WorldCoordinate;
import com.github.ltprc.gamepal.model.map.region.Region;
import com.github.ltprc.gamepal.model.map.world.GameWorld;
import com.github.ltprc.gamepal.service.PlayerService;
import com.github.ltprc.gamepal.service.WebService;
import com.github.ltprc.gamepal.util.BlockUtil;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson.JSON;
import com.github.ltprc.gamepal.model.message.Message;
import com.github.ltprc.gamepal.service.MessageService;
import com.github.ltprc.gamepal.service.UserService;
import com.github.ltprc.gamepal.util.ErrorUtil;

import com.github.ltprc.gamepal.registry.WorldDataRegistry;
@Service
public class MessageServiceImpl implements MessageService {

    private static final Log logger = LogFactory.getLog(MessageServiceImpl.class);
    @Autowired
    private UserService userService;

    @Autowired
    private PlayerService playerService;

    @Autowired
    private WebService webService;

    @Autowired
    private CommandManager commandManager;

    @Autowired
    private SceneManager sceneManager;

    @Autowired
    private WorldDataRegistry worldDataRegistry;

    /**
     * Send one message to the specific receiver.
     * As long as voice message cannot be transmitted by websocket, this method must be used.
     */
    @Override
    public UserResponse sendMessage(SendMessageRequest request) {
        Message msg = new Message(request.getType(), request.getScope(),
                request.getFromUserCode(), request.getToUserCode(), request.getContent());
        UserResponse rst = UserResponse.success();
        if (msg.getType() == MessageConstants.MESSAGE_TYPE_VOICE) {
            collectMessage(msg.getFromUserCode(), new Message(MessageConstants.MESSAGE_TYPE_PRINTED, msg.getScope(),
                    msg.getFromUserCode(), msg.getToUserCode(), MessageConstants.MESSAGE_PRINTED_CONTENT_VOICE));
        }
        collectMessage(msg.getFromUserCode(), msg);
        return rst;
    }

    @Override
    public UserResponse collectMessage(String userCode, Message msg) {
        UserResponse rst = UserResponse.success();
        if (null != msg.getContent() && msg.getContent().indexOf(MessageConstants.COMMAND_PREFIX) == 0) {
            // Command detected
            String commandContent = StringUtils.trim(msg.getContent().substring(1));
            return commandManager.useCommand(userCode, commandContent);
        }
        GameWorld world = userService.getWorldByUserCode(userCode);
        if (null == world) {
            return UserResponse.error(ErrorUtil.ERROR_1016);
        }
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());
        Block player = worldData.getCreatureMap().get(userCode);
        if (null == player) {
            logger.error(ErrorUtil.ERROR_1007 + "userCode: " + userCode);
            return UserResponse.error(ErrorUtil.ERROR_1007);
        }
        Region region = worldData.getRegionMap().get(player.getWorldCoordinate().getRegionNo());
        switch (msg.getScope()) {
            case MessageConstants.SCOPE_GLOBAL:
                worldData.getOnlineMap().keySet().stream()
                        .filter(id -> !StringUtils.equals(id, msg.getFromUserCode()))
                        .forEach(id -> saveMessage(id, msg));
                break;
            case MessageConstants.SCOPE_TEAMMATE:
                worldData.getOnlineMap().keySet().stream()
                        .filter(id -> !StringUtils.equals(id, msg.getFromUserCode()))
                        .filter(id -> StringUtils.equals(playerService.findTopBossId(id),
                                playerService.findTopBossId(msg.getFromUserCode())))
                        .forEach(id -> saveMessage(id, msg));
                break;
            case MessageConstants.SCOPE_INDIVIDUAL:
                saveMessage(msg.getToUserCode(), msg);
                break;
            case MessageConstants.SCOPE_SELF:
                saveMessage(msg.getFromUserCode(), msg);
                break;
            case MessageConstants.SCOPE_NEARBY:
                worldData.getOnlineMap().keySet().stream()
                        .filter(id -> !StringUtils.equals(id, msg.getFromUserCode()))
                        .filter(id -> {
                            Block creature = worldData.getCreatureMap().get(id);
                            if (null == creature) {
                                return false;
                            }
                            BigDecimal distance = BlockUtil.calculatePlanarDistance(region, player.getWorldCoordinate(),
                                    creature.getWorldCoordinate());
                            return null != distance
                                    && distance.compareTo(CreatureConstants.DEFAULT_INDISTINCT_HEARING_RADIUS) <= 0;
                        })
                        .forEach(id -> saveMessage(id, msg));
                break;
            default:
                break;
        }
        if (!StringUtils.equals(msg.getFromUserCode(), msg.getToUserCode())) {
            saveMessage(msg.getFromUserCode(), msg);
        }
        return rst;
    }

    @Override
    public void saveMessage(String userCode, Message msg) {
        GameWorld world = userService.getWorldByUserCode(userCode);
        if (null == world) {
            logger.error(ErrorUtil.ERROR_1019 + "userCode: " + userCode);
            return;
        }
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());
        PlayerInfo senderPlayerInfo = worldData.getPlayerInfoMap().get(userCode);
        if (null == senderPlayerInfo) {
            logger.error(ErrorUtil.ERROR_1007 + "userCode: " + userCode);
            return;
        }
        if (GamePalConstants.PLAYER_TYPE_HUMAN == senderPlayerInfo.getPlayerType()) {
            Map<String, Queue<Message>> messageMap = worldData.getMessageMap();
            messageMap.putIfAbsent(userCode, new LinkedBlockingDeque<>());
            Map<String, Block> creatureMap = worldData.getCreatureMap();
            if (!creatureMap.containsKey(userCode)) {
                logger.error(ErrorUtil.ERROR_1007 + "userCode: " + userCode);
                return;
            }
            Block senderCreature = creatureMap.get(msg.getFromUserCode());
            if (null == senderCreature) {
                logger.error(ErrorUtil.ERROR_1007 + "fromUserCode: " + msg.getFromUserCode());
                return;
            }
            WorldCoordinate senderWc = senderCreature.getWorldCoordinate();
            // Split long message
            IntStream.range(0, msg.getContent().length() / MessageConstants.CHAT_DISPLAY_LINE_CHAR_SIZE_MAX + 1)
                    .mapToObj(i -> msg.getContent().substring(
                            i * MessageConstants.CHAT_DISPLAY_LINE_CHAR_SIZE_MAX,
                            Math.min((i + 1) * MessageConstants.CHAT_DISPLAY_LINE_CHAR_SIZE_MAX, msg.getContent().length())
                    ))
                    .map(content -> new Message(msg.getType(), msg.getScope(), msg.getFromUserCode(), msg.getToUserCode(), content))
                    .forEach(msg1 -> {
                        messageMap.get(userCode).add(msg1);
                        if (MessageConstants.SCOPE_SELF != msg1.getScope()) {
                            sceneManager.addTextDisplayBlock(world, senderWc, BlockConstants.BLOCK_CODE_TEXT_DISPLAY,
                                    msg1.getContent());
                        }
                    });
        } else if (GamePalConstants.PLAYER_TYPE_NPC == senderPlayerInfo.getPlayerType()
                && CreatureConstants.CREATURE_TYPE_HUMAN == senderPlayerInfo.getCreatureType()
                && !StringUtils.equals(userCode, msg.getFromUserCode())) {
            npcReactMessage(userCode, msg);
        }
    }

    private void npcReactMessage(String userCode, Message msg) {
        GameWorld world = userService.getWorldByUserCode(userCode);
        if (null == world) {
            logger.error(ErrorUtil.ERROR_1019 + "userCode: " + userCode);
            return;
        }
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());
        StringBuilder messageSb = new StringBuilder();
        messageSb.append("回答" + worldData.getPlayerInfoMap().get(msg.getFromUserCode()).getNickname()
                + "向你" + worldData.getPlayerInfoMap().get(userCode).getNickname() + "发来的消息。");
        messageSb.append("消息范围:");
        switch (msg.getType()) {
            case MessageConstants.SCOPE_GLOBAL:
                messageSb.append("全局广播 ");
                break;
            case MessageConstants.SCOPE_TEAMMATE:
                messageSb.append("团队内部 ");
                break;
            case MessageConstants.SCOPE_INDIVIDUAL:
                messageSb.append("一对一 ");
                break;
            case MessageConstants.SCOPE_SELF:
                messageSb.append("自己对自己 ");
                break;
            case MessageConstants.SCOPE_NEARBY:
                messageSb.append("附近的人 ");
                break;
        }
        messageSb.append("消息内容:\\\"")
                .append(msg.getContent())
                .append("\\\" ");
        messageSb.append("你的个人信息:")
                .append(playerService.toReadableString(worldData.getCreatureMap().get(userCode),
                        worldData.getPlayerInfoMap().get(userCode)))
                .append(" ");
        messageSb.append("对方个人信息:")
                .append(playerService.toReadableString(worldData.getCreatureMap().get(msg.getFromUserCode()),
                        worldData.getPlayerInfoMap().get(msg.getFromUserCode())))
                .append(" ");
        messageSb.append("你们之间的友好度(整数取值范围" + CreatureConstants.RELATION_MIN)
                .append("至" + CreatureConstants.RELATION_MAX + "):")
                .append(worldData.getRelationMap().get(userCode).get(msg.getFromUserCode()))
                .append(" ");
        messageSb.append("以JSON数组的结构返回结果。");
        messageSb.append("第一项代表回答以后你们之间的友好度(整数取值范围" + CreatureConstants.RELATION_MIN + "至"
                        + CreatureConstants.RELATION_MAX + ")");
        messageSb.append("第二项代表回答回答内容。 ");
        webService.callQwenApiAsync("qwen-plus", messageSb.toString())
                .thenAccept(qwenResponse -> {
                    Optional.ofNullable(qwenResponse)
                            .map(QwenResponse::getOutput)
                            .map(QwenResponse.Output::getText)
                            .filter(text -> !text.trim().isEmpty())
                            .map(text -> {
                                try {
                                    return JSON.parseArray(text).toJavaList(String.class);
                                } catch (Exception e) {
                                    logger.error(ErrorUtil.ERROR_1046 + "userCode: " + userCode);
                                    return null;
                                }
                            })
                            .filter(list -> list.size() >= 2)
                            .ifPresent(qwenResponseList -> {
                                try {
                                    int newRelation = Integer.parseInt(qwenResponseList.get(0));
                                    playerService.setRelation(userCode, msg.getFromUserCode(), newRelation, true, true);
                                } catch (NumberFormatException e) {
                                    logger.error(ErrorUtil.ERROR_1046 + "userCode: " + userCode);
                                    return;
                                }
                                String content = qwenResponseList.get(1);
                                Message returnedMessage = new Message();
                                returnedMessage.setType(MessageConstants.MESSAGE_TYPE_PRINTED);
                                returnedMessage.setScope(MessageConstants.SCOPE_INDIVIDUAL);
                                returnedMessage.setFromUserCode(userCode);
                                returnedMessage.setToUserCode(msg.getFromUserCode());
                                returnedMessage.setContent(content);
                                collectMessage(msg.getFromUserCode(), returnedMessage);
                            });
                })
                .exceptionally(throwable -> {
                    logger.error(ErrorUtil.ERROR_1044 + " message: " + throwable.getMessage());
                    return null;
                });
    }
}
