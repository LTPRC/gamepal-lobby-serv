package com.github.ltprc.gamepal.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.github.ltprc.gamepal.config.BlockConstants;
import com.github.ltprc.gamepal.config.CreatureConstants;
import com.github.ltprc.gamepal.config.FlagConstants;
import com.github.ltprc.gamepal.config.GamePalConstants;
import com.github.ltprc.gamepal.config.SkillConstants;
import com.github.ltprc.gamepal.factory.CreatureFactory;
import com.github.ltprc.gamepal.manager.InteractionManager;
import com.github.ltprc.gamepal.manager.ItemManager;
import com.github.ltprc.gamepal.manager.MiniMapManager;
import com.github.ltprc.gamepal.manager.MovementManager;
import com.github.ltprc.gamepal.manager.SceneManager;
import com.github.ltprc.gamepal.model.message.Message;
import com.github.ltprc.gamepal.model.creature.PlayerInfo;
import com.github.ltprc.gamepal.model.map.block.Block;
import com.github.ltprc.gamepal.model.map.block.BlockInfo;
import com.github.ltprc.gamepal.model.map.block.StructuredBlock;
import com.github.ltprc.gamepal.model.map.coordinate.IntegerCoordinate;
import com.github.ltprc.gamepal.model.map.coordinate.PlanarCoordinate;
import com.github.ltprc.gamepal.model.map.region.Region;
import com.github.ltprc.gamepal.model.map.region.RegionInfo;
import com.github.ltprc.gamepal.model.map.scene.SceneInfo;
import com.github.ltprc.gamepal.service.MessageService;
import com.github.ltprc.gamepal.service.PlayerService;
import com.github.ltprc.gamepal.service.UserService;
import com.github.ltprc.gamepal.service.WebSocketService;
import com.github.ltprc.gamepal.service.WorldService;
import com.github.ltprc.gamepal.util.ContentUtil;
import com.github.ltprc.gamepal.util.ErrorUtil;
import com.github.ltprc.gamepal.util.SkillUtil;
import com.github.ltprc.gamepal.registry.GlobalDataRegistry;
import com.github.ltprc.gamepal.registry.StaticDataRegistry;
import com.github.ltprc.gamepal.registry.WorldDataRegistry;
import lombok.val;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import javax.websocket.Session;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
public class WebSocketServiceImpl implements WebSocketService {

    private static final Log logger = LogFactory.getLog(WebSocketServiceImpl.class);

    @Autowired
    private UserService userService;

    @Autowired
    private PlayerService playerService;

    @Autowired
    private WorldService worldService;

    @Autowired
    private SceneManager sceneManager;

    @Autowired
    private MiniMapManager miniMapManager;

    @Autowired
    private MovementManager movementManager;

    @Autowired
    private ItemManager itemManager;

    @Autowired
    private InteractionManager interactionManager;

    @Autowired
    private MessageService messageService;

    @Autowired
    private WorldDataRegistry worldDataRegistry;

    @Autowired
    private GlobalDataRegistry globalDataRegistry;

    @Autowired
    private StaticDataRegistry staticDataRegistry;

    @Override
    public void onOpen(Session session, String userCode) {
        String[] resolved = resolveUserCode(userCode);
        if (resolved == null) {
            logger.error(ErrorUtil.ERROR_1019);
            return;
        }
        final String blockId = resolved[0];
        final String worldId = resolved[1];
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        worldData.getSessionMap().put(blockId, session);
        resetCachedBlockMapByUser(worldId, blockId);
        interactionManager.focusOnBlock(worldId, blockId, null);
        logger.info("建立连接成功");
        communicate(worldId, blockId, GamePalConstants.WEB_STAGE_START, null);
    }

    @Override
    public void onClose(String userCode) {
        String[] resolved = resolveUserCode(userCode);
        final String blockId = resolved != null ? resolved[0] : userCode;
        final String worldId = resolved != null ? resolved[1] : null;
        if (null != worldId) {
            resetCachedBlockMapByUser(worldId, blockId);
        }
        logger.info("断开连接成功");
        userService.logoff(blockId, worldId, "", false);
    }

    @Override
    public void onMessage(String message) {
        JSONObject jsonObject = JSON.parseObject(message);
        if (null == jsonObject || !jsonObject.containsKey("userCode")) {
            logger.error(ErrorUtil.ERROR_1008);
            return;
        }
        Integer webStageObj = jsonObject.getInteger("webStage");
        if (null == webStageObj) {
            logger.error(ErrorUtil.ERROR_1008);
            return;
        }
        int webStage = webStageObj;
        long timestamp = System.currentTimeMillis();

        // BlockId information - resolve to blockId
        String userCode = jsonObject.getString("userCode");
        String[] resolved = resolveUserCode(userCode);
        if (resolved == null) {
            return;
        }
        final String blockId = resolved[0];
        final String worldId = resolved[1];
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        Block player = worldData.getCreatureMap().get(blockId);
        if (null == player) {
            logger.error(ErrorUtil.ERROR_1007 + "blockId: " + blockId);
            return;
        }
        PlayerInfo playerInfo = worldData.getPlayerInfoMap().get(blockId);
        if (null == playerInfo) {
            logger.error(ErrorUtil.ERROR_1007 + "blockId: " + blockId);
            return;
        }
        // Update onlineMap
        worldService.registerOnline(worldId, blockId, timestamp);

        // Check functions
        JSONObject functions = null;
        if (jsonObject.containsKey("functions")) {
            functions = jsonObject.getJSONObject("functions");
            if (functions.containsKey("updatePlayerInfoCharacter")) {
                playerService.updatePlayerInfoCharacter(worldId, blockId, functions.getJSONObject("updatePlayerInfoCharacter"));
            }
            if (functions.containsKey("settleCreatureAcceleration")) {
                JSONObject settleAcceleration = functions.getJSONObject("settleCreatureAcceleration");
                PlanarCoordinate accelerationCoordinate = new PlanarCoordinate(settleAcceleration.getBigDecimal("x"),
                        settleAcceleration.getBigDecimal("y"));
                Integer movementMode = settleAcceleration.getInteger("movementMode");
//                movementManager.settleCreatureAcceleration(worldId, player, accelerationCoordinate, movementMode);
                worldData.getFlagMap().get(blockId)[FlagConstants.FLAG_UPDATE_MOVEMENT] = true;
                worldData.getControlInfoMap().get(blockId).setAcceleration(accelerationCoordinate);
                worldData.getControlInfoMap().get(blockId).setMovementMode(movementMode);
            }
            if (functions.containsKey("useItems")) {
                JSONArray useItems = functions.getJSONArray("useItems");
                useItems.forEach(useItem -> {
                    String itemNo = ((JSONObject) useItem).getString("itemNo");
                    int itemAmount = ((JSONObject) useItem).getInteger("itemAmount");
                    itemManager.useItem(worldId, blockId, itemNo, itemAmount);
                });
            }
            if (functions.containsKey("getItems")) {
                JSONArray getItems = functions.getJSONArray("getItems");
                getItems.forEach(getItem -> {
                    String itemNo = ((JSONObject) getItem).getString("itemNo");
                    int itemAmount = ((JSONObject) getItem).getInteger("itemAmount");
                    itemManager.getItem(worldId, blockId, itemNo, itemAmount, true);
                });
            }
            if (functions.containsKey("getPreservedItems")) {
                JSONArray getPreservedItems = functions.getJSONArray("getPreservedItems");
                getPreservedItems.forEach(getPreservedItem -> {
                    String itemNo = ((JSONObject) getPreservedItem).getString("itemNo");
                    int itemAmount = ((JSONObject) getPreservedItem).getInteger("itemAmount");
                    itemManager.getPreservedItem(worldId, blockId, itemNo, itemAmount);
                });
            }
            if (functions.containsKey("getInteractedItems")) {
                JSONArray getInteractedItems = functions.getJSONArray("getInteractedItems");
                getInteractedItems.forEach(getInteractedItem -> {
                    String itemNo = ((JSONObject) getInteractedItem).getString("itemNo");
                    int itemAmount = ((JSONObject) getInteractedItem).getInteger("itemAmount");
                    itemManager.getInteractedItem(worldId, blockId, itemNo, itemAmount);
                });
            }
            if (functions.containsKey("recycleItems")) {
                JSONArray recycleItems = functions.getJSONArray("recycleItems");
                recycleItems.forEach(recycleItem -> {
                    String itemNo = ((JSONObject) recycleItem).getString("itemNo");
                    int itemAmount = ((JSONObject) recycleItem).getInteger("itemAmount");
                    itemManager.recycleItem(worldId, blockId, itemNo, itemAmount);
                });
            }
            if (functions.containsKey("useRecipes")) {
                JSONArray useRecipes = functions.getJSONArray("useRecipes");
                useRecipes.forEach(useRecipe -> {
                    String recipeNo = ((JSONObject) useRecipe).getString("recipeNo");
                    int recipeAmount = ((JSONObject) useRecipe).getInteger("recipeAmount");
                    itemManager.useRecipe(worldId, blockId, recipeNo, recipeAmount);
                });
            }
            // Collect incoming messages
            if (functions.containsKey("addMessages")) {
                JSONArray messages = functions.getJSONArray("addMessages");
                if (null != messages) {
                    messages.stream()
                            .map(obj -> JSON.parseObject(String.valueOf(obj), Message.class))
                            .forEach(msg -> {
                                // Always use session's blockId as sender (frontend doesn't know its blockId)
                                msg.setFromBlockId(blockId);
                                // Resolve toBlockId from userCode to blockId if needed
                                if (msg.getToBlockId() != null && !worldData.getCreatureMap().containsKey(msg.getToBlockId())) {
                                    String[] resolvedTarget = resolveUserCode(msg.getToBlockId());
                                    if (resolvedTarget != null) {
                                        msg.setToBlockId(resolvedTarget[0]);
                                    }
                                }
                                messageService.collectMessage(worldId, blockId, msg);
                            });
                }
            }
            if (functions.containsKey("addDrops")) {
                JSONArray drops = functions.getJSONArray("addDrops");
                if (null != drops) {
                    drops.forEach(obj -> {
                        String itemNo = ((JSONObject) obj).getString("itemNo");
                        int itemAmount = ((JSONObject) obj).getInteger("itemAmount");
                        if (itemManager.getItem(worldId, blockId, itemNo, -1 * itemAmount, true)) {
                            playerService.addDrop(worldId, blockId, itemNo, itemAmount);
                        }
                    });
                }
            }
            if (functions.containsKey("setRelation")) {
                JSONObject setRelation = functions.getJSONObject("setRelation");
                String targetUserCode = setRelation.getString("userCode");
                String blockId2 = setRelation.getString("nextBlockId");
                String[] resolvedTarget = resolveUserCode(targetUserCode);
                String resolvedBlockId1 = resolvedTarget != null ? resolvedTarget[0] : targetUserCode;
                int newRelation = setRelation.getInteger("newRelation");
                boolean isAbsolute = setRelation.getBoolean("isAbsolute");
                val setRelationRst = playerService.setRelation(worldId, resolvedBlockId1, blockId2, newRelation, isAbsolute, true);
                if (!setRelationRst.isSuccess()) {
                    logger.warn(setRelationRst);
                }
            }
            if (functions.containsKey("interactBlocks")) {
                JSONArray interactBlocks = functions.getJSONArray("interactBlocks");
                interactBlocks.forEach(interactBlock ->
                        interactionManager.interactBlocks(worldId, blockId,
                                ((JSONObject) interactBlock).getInteger("interactionCode")));
            }
            if (functions.containsKey("terminalInputs")) {
//                JSONArray terminalInputs = functions.getJSONArray("terminalInputs");
//                for (Object terminalInput : terminalInputs) {
//                    String id = ((JSONObject) terminalInput).getString("id");
//                    Terminal terminal = worldData.getTerminalMap().get(id);
//                    if (null == terminal) {
//                        logger.error(ErrorUtil.ERROR_1021 + " blockId: " + blockId);
//                    } else {
//                        stateMachineService.gameTerminalInput((GameTerminal) terminal, ((JSONObject) terminalInput).getString("content"));
//                    }
//                }
            }
            if (functions.containsKey("useSkills")) {
                JSONArray useSkills = functions.getJSONArray("useSkills");
                for (int i = 0; i < SkillConstants.SKILL_LENGTH; i++) {
                    playerService.useSkill(worldId, blockId, i, (Boolean) useSkills.get(i));
                }
            }
            if (functions.containsKey("setMember")) {
                JSONObject setMember = functions.getJSONObject("setMember");
                String targetUserCode = setMember.getString("userCode");
                String blockId2 = setMember.getString("nextBlockId");
                String[] resolvedTarget = resolveUserCode(targetUserCode);
                String resolvedBlockId1 = resolvedTarget != null ? resolvedTarget[0] : targetUserCode;
                playerService.setMember(worldId, blockId, resolvedBlockId1, blockId2, true);
            }
        }
//        logger.debug("RSP执行耗时: " + (System.currentTimeMillis() - timestamp) + " 毫秒");

        // Reply automatically
        communicate(worldId, blockId, webStage, functions);
    }

    public void communicate(String worldId, String blockId, int webStage, JSONObject functions) {
        JSONObject rst = ContentUtil.generateRst();
        long timestamp = System.currentTimeMillis();

        // Static information
        if (webStage == GamePalConstants.WEB_STAGE_START) {
            JSONObject staticDataObj = new JSONObject();
            JSONObject itemsObj = new JSONObject();
            itemsObj.putAll(staticDataRegistry.getItemMap());
            staticDataObj.put("items", itemsObj);
            JSONObject recipesObj = new JSONObject();
            recipesObj.putAll(staticDataRegistry.getRecipeMap());
            staticDataObj.put("recipes", recipesObj);
            JSONObject structuresObj = new JSONObject();
            structuresObj.putAll(staticDataRegistry.getStructureMap().entrySet().stream()
                    .collect(Collectors.toMap(
                            entry -> String.valueOf(entry.getKey()),
                            Map.Entry::getValue
                    )));
            staticDataObj.put("structures", structuresObj);
            rst.put("staticData", staticDataObj);
        }

        // BlockId information
        if (null == worldId) {
            logger.warn(ErrorUtil.ERROR_1016 + "blockId: " + blockId);
            rst.put("userCode", blockId);
            rst.put("error", ErrorUtil.ERROR_1016);
            transmit(rst, blockId, null);
            return;
        }

        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        String realUserCode = resolveBlockIdToUserCode(blockId, worldData);
        rst.put("userCode", realUserCode);

        // Return stored token
        String token = worldData.getTokenMap().get(blockId);
        rst.put("token", token);

        // Return worldInfo
        JSONObject worldInfo = new JSONObject();
        worldInfo.put("worldTime", globalDataRegistry.getWorldInfoMap().get(worldId).getWorldTime());
        worldInfo.put("worldTimeSunriseBegin", GamePalConstants.WORLD_TIME_SUNRISE_BEGIN);
        worldInfo.put("worldTimeSunriseEnd", GamePalConstants.WORLD_TIME_SUNRISE_END);
        worldInfo.put("worldTimeSunsetBegin", GamePalConstants.WORLD_TIME_SUNSET_BEGIN);
        worldInfo.put("worldTimeSunsetEnd", GamePalConstants.WORLD_TIME_SUNSET_END);
        worldInfo.put("windDirection", globalDataRegistry.getWorldInfoMap().get(worldId).getWindDirection());
        worldInfo.put("windSpeed", globalDataRegistry.getWorldInfoMap().get(worldId).getWindSpeed());
        rst.put("worldInfo", worldInfo);

        // Flush messages automatically (convert blockId to userCode for human players)
        Map<String, Queue<Message>> messageMap = worldData.getMessageMap();
        if (messageMap.containsKey(blockId) && !messageMap.get(blockId).isEmpty()) {
            JSONArray messages = new JSONArray();
            for (Message msg : messageMap.get(blockId)) {
                String fromId = msg.getFromBlockId();
                String toId = msg.getToBlockId();
                PlayerInfo fromPlayerInfo = worldData.getPlayerInfoMap().get(fromId);
                if (fromPlayerInfo != null && fromPlayerInfo.getPlayerType() == GamePalConstants.PLAYER_TYPE_HUMAN) {
                    String fromUserCode = resolveBlockIdToUserCode(fromId, worldData);
                    if (!fromUserCode.equals(fromId)) {
                        fromId = fromUserCode;
                    }
                }
                PlayerInfo toPlayerInfo = worldData.getPlayerInfoMap().get(toId);
                if (toPlayerInfo != null && toPlayerInfo.getPlayerType() == GamePalConstants.PLAYER_TYPE_HUMAN) {
                    String toUserCode = resolveBlockIdToUserCode(toId, worldData);
                    if (!toUserCode.equals(toId)) {
                        toId = toUserCode;
                    }
                }
                messages.add(new Message(msg.getType(), msg.getScope(), fromId, toId, msg.getContent()));
            }
            messageMap.get(blockId).clear();
            rst.put("messages", messages);
        }
        rst.put("textDisplayMap", worldData.getTextDisplayMap());

        // Return playerInfos
        // Old block format 24/09/30
        Map<String, Block> creatureMap = worldData.getCreatureMap();
        if (!creatureMap.containsKey(blockId)) {
            logger.error(ErrorUtil.ERROR_1007 + "blockId: " + blockId);
            rst.put("error", ErrorUtil.ERROR_1007);
            transmit(rst, blockId, worldId);
            return;
        }
        // Only detected active creatures and all human players will be collected 24/08/31
        Block player = creatureMap.get(blockId);
        JSONObject playerInfos = new JSONObject();
        creatureMap.values().stream()
                .filter(player1 -> worldData.getPlayerInfoMap().get(player1.getBlockInfo().getId()).getPlayerType() == GamePalConstants.PLAYER_TYPE_HUMAN)
                .filter(player1 -> StringUtils.equals(blockId, player1.getBlockInfo().getId())
                        || worldData.getPlayerInfoMap().get(player1.getBlockInfo().getId()).getPlayerStatus() == GamePalConstants.PLAYER_STATUS_RUNNING)
                .forEach(player1 -> playerInfos.put(player1.getBlockInfo().getId(),
                        sceneManager.convertBlock2OldBlockInstance(worldId, blockId, player1, true, timestamp)));
//                        worldData.getPlayerInfoMap().get(player1.getBlockInfo().getId())));
        creatureMap.values().stream()
                .filter(player1 -> playerService.validateActiveness(worldId, player1.getBlockInfo().getId()))
                .filter(player1 -> SkillUtil.isSceneDetected(player, player1.getWorldCoordinate(), 2))
                .forEach(player1 -> playerInfos.put(player1.getBlockInfo().getId(),
                        sceneManager.convertBlock2OldBlockInstance(worldId, blockId, player1, true, timestamp)));
//                        worldData.getPlayerInfoMap().get(player1.getBlockInfo().getId())));
        // Ensure current player is accessible by userCode (frontend expects playerInfos[userCode])
        JSONObject currentPlayerInfo = sceneManager.convertBlock2OldBlockInstance(worldId, blockId, player, true, timestamp);
        if (currentPlayerInfo != null) {
            playerInfos.put(realUserCode, currentPlayerInfo);
        }

        rst.put("bagInfo", worldData.getBagInfoMap().get(blockId));
        if (worldData.getInteractionInfoMap().containsKey(blockId)) {
            if (BlockConstants.BLOCK_TYPE_STORAGE == worldData.getInteractionInfoMap().get(blockId).getType()) {
                rst.put("interactedBagInfo", worldData.getPreservedBagInfoMap().get(blockId));
            } else if (worldData.getBagInfoMap().containsKey(worldData.getInteractionInfoMap().get(blockId).getId())) {
                rst.put("interactedBagInfo", worldData.getBagInfoMap().get(worldData.getInteractionInfoMap().get(blockId).getId()));
            }
        }

        // Return relations
        JSONObject relations = new JSONObject();
        relations.putAll(playerService.getRelationMapByBlockId(worldId, blockId));
        rst.put("relations", relations);
//        JSONArray terminalOutputs = new JSONArray();
//        worldData.getTerminalMap().entrySet().stream()
//                .filter(entry -> blockId.equals(entry.getValue().getUserCode()))
//                .forEach(entry -> {
//                    entry.getValue().flushOutput().forEach(output -> {
//                        JSONObject terminalOutput = new JSONObject();
//                        terminalOutput.put("content", output);
//                        terminalOutputs.add(terminalOutput);
//                    });
//                    JSONObject gameOutput = ((GameTerminal) entry.getValue()).getGameOutput();
//                    if (null != gameOutput) {
//                        terminalOutputs.add(gameOutput);
//                    }
//                });
//        if (!terminalOutputs.isEmpty()) {
//            rst.put("terminalOutputs", terminalOutputs);
//        }

        // Return regionInfo not region 24/03/18
        Region region = worldData.getRegionMap().get(player.getWorldCoordinate().getRegionNo());
        rst.put("regionInfo", JSON.toJSON(new RegionInfo(region)));

        // Return SceneInfos
        JSONArray sceneInfos = new JSONArray();
        region.getScenes().values().stream()
                .filter(scene -> SkillUtil.isSceneDetected(player, scene.getSceneCoordinate(), 2))
                .forEach(scene -> {
            SceneInfo sceneInfo = new SceneInfo(scene);
            sceneInfos.add(sceneInfo);
            if (scene.getSceneCoordinate().equals(player.getWorldCoordinate().getSceneCoordinate())) {
                rst.put("sceneInfo", JSON.toJSON(sceneInfo));
            }
        });
        rst.put("sceneInfos", sceneInfos);

        // Collect grids and altitudes
        if (worldData.getFlagMap().get(blockId)[FlagConstants.FLAG_UPDATE_GRIDS]) {
            int[][] grids = sceneManager.collectGridsByBlockId(worldId, blockId, 2);
            rst.put("grids", grids);
            BigDecimal[][] altitudes = sceneManager.collectAltitudesByBlockId(worldId, blockId, 2);
            rst.put("altitudes", altitudes);
        }

        // Collect blocks
        Queue<StructuredBlock> blockQueue = sceneManager.collectSurroundingBlocks(worldId, player, 2);
        // Remove not detected blocks
        Map<String, Long> cachedBlockMap = worldData.getCachedBlockMap().get(blockId);
        Set<String> queueIds = blockQueue.stream()
                .map(StructuredBlock::getBlock)
                .map(Block::getBlockInfo)
                .map(BlockInfo::getId)
                .collect(Collectors.toSet());
        // Create a copy of keys to avoid ConcurrentModificationException
        Set<String> keysToRemove = cachedBlockMap.keySet().stream()
                .filter(id -> !queueIds.contains(id))
                .collect(Collectors.toSet());
        cachedBlockMap.keySet().removeAll(keysToRemove);
        // Traverse every collected block
        JSONArray blocks = new JSONArray();
        JSONArray blockIdList = new JSONArray();
        interactionManager.focusOnBlock(worldId, blockId, null);
        while (!CollectionUtils.isEmpty(blockQueue)) {
            Block block = blockQueue.poll().getBlock();
            if (null == block || null == block.getBlockInfo()) {
                blockQueue.clear();
                break;
            }
            if (StringUtils.isNotBlank(block.getBlockInfo().getId())) {
                blockIdList.add(block.getBlockInfo().getId());
            }
            if (block.getBlockInfo().getType() == BlockConstants.BLOCK_TYPE_HUMAN_REMAIN_CONTAINER) {
                playerInfos.put(block.getBlockInfo().getId(),
                        sceneManager.convertBlock2OldBlockInstance(worldId, blockId, block, true, timestamp));
            }

            // Update blocks to be interacted possibly
            if (!worldData.getInteractionInfoMap().containsKey(blockId)
                    || !StringUtils.equals(block.getBlockInfo().getId(),
                    worldData.getInteractionInfoMap().get(blockId).getId())) {
                interactionManager.focusOnBlock(worldId, blockId, block);
            }

            // Skip unchanged static blocks - check timestamp before expensive conversion
            int blockType = block.getBlockInfo().getType();
            boolean alwaysSend = blockType == BlockConstants.BLOCK_TYPE_PLAYER
                    || blockType == BlockConstants.BLOCK_TYPE_HUMAN_REMAIN_CONTAINER;
            long lastSentTime = cachedBlockMap.getOrDefault(block.getBlockInfo().getId(), 0L);
            if (!alwaysSend && lastSentTime == block.getBlockInfo().getTimeUpdated()) {
                continue;
            }

            // Convert and transmit only changed or always-sent blocks
            JSONObject convertedBlock = sceneManager.convertBlock2OldBlockInstance(worldId, blockId, block, false, timestamp);
            if (null != convertedBlock) {
                blocks.add(convertedBlock);
                cachedBlockMap.put(block.getBlockInfo().getId(), block.getBlockInfo().getTimeUpdated());
            }
        }
        rst.put("playerInfos", playerInfos);
        rst.put("blocks", blocks);
        rst.put("blockIdList", blockIdList);

        // Response of functions 24/03/17
        JSONObject functionsResponse = new JSONObject();
        JSONObject miniMap = new JSONObject();
        if (null != functions) {
            if (Boolean.TRUE.equals(functions.getBoolean("createPlayerInfoInstance"))) {
                functionsResponse.put("createPlayerInfoInstance", CreatureFactory.createCreatureInstance(
                        GamePalConstants.PLAYER_TYPE_HUMAN, CreatureConstants.CREATURE_TYPE_HUMAN));
            }
            if (Boolean.TRUE.equals(functions.getBoolean("updateMiniMap"))) {
                JSONArray background = miniMapManager.generateMiniMapBackground(region,
                        new IntegerCoordinate(GamePalConstants.MINI_MAP_DEFAULT_SIZE, GamePalConstants.MINI_MAP_DEFAULT_SIZE));
                miniMap.put("background", background);
            }
        }
        rst.put("functions", functionsResponse);
        IntegerCoordinate sceneCoordinate = miniMapManager.getMiniMapSceneCoordinate(region,
                new IntegerCoordinate(GamePalConstants.MINI_MAP_DEFAULT_SIZE, GamePalConstants.MINI_MAP_DEFAULT_SIZE),
                player.getWorldCoordinate().getSceneCoordinate());
        miniMap.put("sceneCoordinate", sceneCoordinate);
        rst.put("miniMap", miniMap);

        // Latest timestamp
        rst.put("currentSecond", Instant.now().getEpochSecond() % 60);
        rst.put("currentMillisecond", Instant.now().getNano() / 1000_000);

        rst.put("interactionInfo", worldData.getInteractionInfoMap().get(blockId));

        rst.put("flags", worldData.getFlagMap().get(blockId));
        // Clear flags
        worldData.getFlagMap().put(blockId, new boolean[FlagConstants.FLAG_LENGTH]);

//        if (timestamp % 10 == 0) {
//            analyzeJsonContent(rst);
//        }
        transmit(rst, blockId, worldId);

//        logger.debug("COM执行耗时: " + (System.currentTimeMillis() - timestamp) + " 毫秒");
    }

    private void transmit(JSONObject rst, String blockId, String worldId) {
        // Communicate
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        String content = JSON.toJSONString(rst, SerializerFeature.DisableCircularReferenceDetect);
        Session session = worldData.getSessionMap().get(blockId);
        if (null == session || !session.isOpen()) {
            logger.warn(ErrorUtil.ERROR_1003 + "blockId: " + blockId);
            return;
        }
        try {
            // Use async remote - if a previous send is still in progress, this will throw
            // IllegalStateException which we silently ignore (next frame will deliver fresh state)
            session.getAsyncRemote().sendText(content);
        } catch (IllegalStateException e) {
            // Another send is in progress - skip this frame (acceptable for real-time game)
            logger.debug("Send skipped (endpoint busy) for blockId: " + blockId);
        } catch (Exception e) {
            logger.warn(ErrorUtil.ERROR_1010 + "blockId: " + blockId + ", exception: " + e.getClass().getSimpleName() + " - " + e.getMessage(), e);
            try {
                session.close();
            } catch (IOException ex) {
                logger.error("Failed to close session for blockId: " + blockId, ex);
            }
        }
    }

    private static void analyzeJsonContentOld(JSONObject rst) {
        logger.info("Analyze json content now...");
        int totalLength = 0;
        for (String key : rst.keySet()) {
            Object value = rst.get(key);
            String valueAsString = value.toString();
            int length = valueAsString.length();
            logger.info("Key: " + key + ", Value Length: " + length);
            if (key.equals("playerInfos")) {
                JSONObject playerInfos = rst.getJSONObject(key);
                logger.info("playerInfos.count: " + playerInfos.keySet().size());
//                for (String blockId : playerInfos.keySet()) {
//                    logger.info("blockId: " + blockId);
//                    logger.info("playerInfo.size: " + playerInfos.getJSONObject(blockId).toString().length());
////                    for (String key2 : playerInfos.getJSONObject(blockId).keySet()) {
////                        logger.info("playerInfo.Key: " + key2 + ", Value Length: " + String.valueOf(playerInfos.getJSONObject(blockId).get(key2)).length());
////                    }
//                }
            }
            totalLength += length;
        }
        logger.info("Total length of all values: " + totalLength);
    }

    private static void analyzeJsonContent(JSONObject rst) {
        System.out.println("=== JSON 字段尺寸分析 (UTF-8 bytes) ===");
        long totalBytes = 0;

        for (String key : rst.keySet()) {
            Object value = rst.get(key);
            String valueStr = JSONObject.toJSONString(value); // 保持结构

            // 计算 UTF-8 字节长度（这是网络传输的实际大小）
            int byteSize = valueStr.getBytes(StandardCharsets.UTF_8).length;
            totalBytes += byteSize;

            System.out.printf("  %-20s : %6d bytes -> %s%n",
                    ("\"" + key + "\""),
                    byteSize,
                    truncate(valueStr, 50)
            );
        }

        System.out.println("----------------------------------------");
        System.out.println("Total size: " + totalBytes + " bytes");
        System.out.println("Full JSON size: " + rst.toString().getBytes(StandardCharsets.UTF_8).length + " bytes");
        System.out.println("========================================\n");
    }

    // 辅助方法：截断长字符串用于显示
    private static String truncate(String str, int maxLength) {
        if (str.length() <= maxLength) return str;
        return str.substring(0, maxLength - 3) + "...";
    }

    @Override
    public void resetCachedBlockMapByUser(String worldId, String blockId) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        worldData.getCachedBlockMap().put(blockId, new ConcurrentHashMap<>());
    }

    @Override
    public void resetCachedBlockMapByBlock(String worldId, String id) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        worldData.getCachedBlockMap().values()
                .forEach(cachedBlockMap -> cachedBlockMap.remove(id));
    }

    @Override
    public void resetCachedBlockMapByUserAndBlock(String worldId, String blockId, String id) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        worldData.getCachedBlockMap().get(blockId).remove(id);
    }

    /**
     * Resolves blockId to [blockId, worldId].
     * For human players: looks up userBlockIdMap.
     * For NPCs: blockId is already the blockId.
     * Returns null if not found in any world.
     */
    private String[] resolveUserCode(String userCode) {
        for (Map.Entry<String, WorldDataRegistry.WorldData> entry : worldDataRegistry.getWorlds().entrySet()) {
            String resolved = entry.getValue().getUserBlockIdMap().get(userCode);
            if (resolved != null) {
                return new String[]{resolved, entry.getKey()};
            }
        }
        String worldId = userService.getWorldIdByUserCode(userCode);
        if (null != worldId) {
            return new String[]{userCode, worldId};
        }
        return null;
    }

    /**
     * Reverse-lookup: finds the real userCode for a given blockId.
     * Returns blockId itself if no human player mapping exists (e.g. NPCs).
     */
    private String resolveBlockIdToUserCode(String blockId, WorldDataRegistry.WorldData worldData) {
        for (Map.Entry<String, String> entry : worldData.getUserBlockIdMap().entrySet()) {
            if (blockId.equals(entry.getValue())) {
                return entry.getKey();
            }
        }
        return blockId;
    }
}
