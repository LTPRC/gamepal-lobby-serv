package com.github.ltprc.gamepal.service.impl;

import java.math.BigDecimal;
import java.util.Map;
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
     * Send one messages to the specific receiver.
     * As long as voice message cannot be transmitted by websocket, this method must be used.
     */
    @Override
    public UserResponse sendMessage(SendMessageRequest request) {
        Message msg = new Message(request.getType(), request.getScope(),
                request.getFromBlockId(), request.getToBlockId(), request.getContent());
        UserResponse rst = UserResponse.success();
        String worldId = null;
        for (Map.Entry<String, WorldDataRegistry.WorldData> entry : worldDataRegistry.getWorlds().entrySet()) {
            if (entry.getValue().getCreatureMap().containsKey(msg.getFromBlockId())) { worldId = entry.getKey(); break; }
        }
        if (null == worldId) { worldId = userService.getWorldIdByUserCode(msg.getFromBlockId()); }
        if (msg.getType() == MessageConstants.MESSAGE_TYPE_VOICE) {
            collectMessage(worldId, msg.getFromBlockId(), new Message(MessageConstants.MESSAGE_TYPE_PRINTED, msg.getScope(),
                    msg.getFromBlockId(), msg.getToBlockId(), MessageConstants.MESSAGE_PRINTED_CONTENT_VOICE));
        }
        collectMessage(worldId, msg.getFromBlockId(), msg);
        return rst;
    }

    @Override
    public UserResponse collectMessage(String worldId, String blockId, Message msg) {
        UserResponse rst = UserResponse.success();
        if (null != msg.getContent() && msg.getContent().indexOf(MessageConstants.COMMAND_PREFIX) == 0) {
            // Command detected
            String commandContent = StringUtils.trim(msg.getContent().substring(1));
            return commandManager.useCommand(worldId, blockId, commandContent);
        }
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        Block player = worldData.getCreatureMap().get(blockId);
        if (null == player) {
            logger.error(ErrorUtil.ERROR_1007 + "blockId: " + blockId);
            return UserResponse.error(ErrorUtil.ERROR_1007);
        }
        Region region = worldData.getRegionMap().get(player.getWorldCoordinate().getRegionNo());
        switch (msg.getScope()) {
            case MessageConstants.SCOPE_GLOBAL:
                worldData.getOnlineMap().keySet().stream()
                        .filter(id -> !StringUtils.equals(id, msg.getFromBlockId()))
                        .forEach(id -> saveMessage(worldId, id, msg));
                break;
            case MessageConstants.SCOPE_TEAMMATE:
                worldData.getOnlineMap().keySet().stream()
                        .filter(id -> !StringUtils.equals(id, msg.getFromBlockId()))
                        .filter(id -> StringUtils.equals(playerService.findTopBossBlockId(worldId, id),
                                playerService.findTopBossBlockId(worldId, msg.getFromBlockId())))
                        .forEach(id -> saveMessage(worldId, id, msg));
                break;
            case MessageConstants.SCOPE_INDIVIDUAL:
                saveMessage(worldId, msg.getToBlockId(), msg);
                break;
            case MessageConstants.SCOPE_SELF:
                saveMessage(worldId, msg.getFromBlockId(), msg);
                break;
            case MessageConstants.SCOPE_NEARBY:
                worldData.getOnlineMap().keySet().stream()
                        .filter(id -> !StringUtils.equals(id, msg.getFromBlockId()))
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
                        .forEach(id -> saveMessage(worldId, id, msg));
                break;
            default:
                break;
        }
        if (!StringUtils.equals(msg.getFromBlockId(), msg.getToBlockId())) {
            saveMessage(worldId, msg.getFromBlockId(), msg);
        }
        return rst;
    }

    @Override
    public void saveMessage(String worldId, String blockId, Message msg) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        PlayerInfo senderPlayerInfo = worldData.getPlayerInfoMap().get(blockId);
        if (null == senderPlayerInfo) {
            logger.error(ErrorUtil.ERROR_1007 + "blockId: " + blockId);
            return;
        }
        if (GamePalConstants.PLAYER_TYPE_HUMAN == senderPlayerInfo.getPlayerType()) {
            Map<String, Queue<Message>> messageMap = worldData.getMessageMap();
            messageMap.putIfAbsent(blockId, new LinkedBlockingDeque<>());
            Map<String, Block> creatureMap = worldData.getCreatureMap();
            if (!creatureMap.containsKey(blockId)) {
                logger.error(ErrorUtil.ERROR_1007 + "blockId: " + blockId);
                return;
            }
            Block senderCreature = msg.getFromBlockId() != null ? creatureMap.get(msg.getFromBlockId()) : null;
            if (null == senderCreature) {
                logger.error(ErrorUtil.ERROR_1007 + "fromBlockId: " + msg.getFromBlockId());
                return;
            }
            WorldCoordinate senderWc = senderCreature.getWorldCoordinate();
            // Split long message
            IntStream.range(0, msg.getContent().length() / MessageConstants.CHAT_DISPLAY_LINE_CHAR_SIZE_MAX + 1)
                    .mapToObj(i -> msg.getContent().substring(
                            i * MessageConstants.CHAT_DISPLAY_LINE_CHAR_SIZE_MAX,
                            Math.min((i + 1) * MessageConstants.CHAT_DISPLAY_LINE_CHAR_SIZE_MAX, msg.getContent().length())
                    ))
                    .map(content -> new Message(msg.getType(), msg.getScope(), msg.getFromBlockId(), msg.getToBlockId(), content))
                    .forEach(msg1 -> {
                        messageMap.get(blockId).add(msg1);
                        if (MessageConstants.SCOPE_SELF != msg1.getScope()) {
                            sceneManager.addTextDisplayBlock(worldId, senderWc, BlockConstants.BLOCK_CODE_TEXT_DISPLAY,
                                    msg1.getContent());
                        }
                    });
        } else if (GamePalConstants.PLAYER_TYPE_NPC == senderPlayerInfo.getPlayerType()
                && CreatureConstants.CREATURE_TYPE_HUMAN == senderPlayerInfo.getCreatureType()
                && !StringUtils.equals(blockId, msg.getFromBlockId())) {
            npcReactMessage(worldId, blockId, msg);
        }
    }

    private void npcReactMessage(String worldId, String blockId, Message msg) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        StringBuilder messageSb = new StringBuilder();
        messageSb.append("回答" + worldData.getPlayerInfoMap().get(msg.getFromBlockId()).getNickname()
                + "向你" + worldData.getPlayerInfoMap().get(blockId).getNickname() + "发来的消息。");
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
                .append(playerService.toReadableString(worldData.getCreatureMap().get(blockId),
                        worldData.getPlayerInfoMap().get(blockId)))
                .append(" ");
        messageSb.append("对方个人信息:")
                .append(playerService.toReadableString(worldData.getCreatureMap().get(msg.getFromBlockId()),
                        worldData.getPlayerInfoMap().get(msg.getFromBlockId())))
                .append(" ");
        messageSb.append("你们之间的友好度(整数取值范围" + CreatureConstants.RELATION_MIN)
                .append("至" + CreatureConstants.RELATION_MAX + "):")
                .append(playerService.getRelationMapByBlockId(worldId, blockId).getOrDefault(msg.getFromBlockId(), CreatureConstants.RELATION_INIT))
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
                                    logger.error(ErrorUtil.ERROR_1046 + "blockId: " + blockId);
                                    return null;
                                }
                            })
                            .filter(list -> list.size() >= 2)
                            .ifPresent(qwenResponseList -> {
                                try {
                                    int newRelation = Integer.parseInt(qwenResponseList.get(0));
                                    playerService.setRelation(worldId, blockId, msg.getFromBlockId(), newRelation, true, true);
                                } catch (NumberFormatException e) {
                                    logger.error(ErrorUtil.ERROR_1046 + "blockId: " + blockId);
                                    return;
                                }
                                String content = qwenResponseList.get(1);
                                Message returnedMessage = new Message();
                                returnedMessage.setType(MessageConstants.MESSAGE_TYPE_PRINTED);
                                returnedMessage.setScope(MessageConstants.SCOPE_INDIVIDUAL);
                                returnedMessage.setFromBlockId(blockId);
                                returnedMessage.setToBlockId(msg.getFromBlockId());
                                returnedMessage.setContent(content);
                                collectMessage(worldId, msg.getFromBlockId(), returnedMessage);
                            });
                })
                .exceptionally(throwable -> {
                    logger.error(ErrorUtil.ERROR_1044 + " message: " + throwable.getMessage());
                    return null;
                });
    }
}
