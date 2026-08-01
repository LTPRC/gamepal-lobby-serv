package com.github.ltprc.gamepal.manager.impl;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.github.ltprc.gamepal.config.BlockConstants;
import com.github.ltprc.gamepal.config.BuffConstants;
import com.github.ltprc.gamepal.config.CreatureConstants;
import com.github.ltprc.gamepal.config.FlagConstants;
import com.github.ltprc.gamepal.config.GamePalConstants;
import com.github.ltprc.gamepal.config.MovementConstants;
import com.github.ltprc.gamepal.config.SkillConstants;
import com.github.ltprc.gamepal.factory.BlockFactory;
import com.github.ltprc.gamepal.factory.CreatureFactory;
import com.github.ltprc.gamepal.manager.BuffManager;
import com.github.ltprc.gamepal.manager.ItemManager;
import com.github.ltprc.gamepal.manager.MovementManager;
import com.github.ltprc.gamepal.manager.NpcManager;
import com.github.ltprc.gamepal.manager.SceneManager;
import com.github.ltprc.gamepal.model.creature.ControlInfo;
import com.github.ltprc.gamepal.model.creature.BagInfo;
import com.github.ltprc.gamepal.model.creature.PlayerInfo;
import com.github.ltprc.gamepal.model.creature.Skill;
import com.github.ltprc.gamepal.model.item.Item;
import com.github.ltprc.gamepal.model.item.Tool;
import com.github.ltprc.gamepal.model.map.block.Block;
import com.github.ltprc.gamepal.model.map.block.BlockInfo;
import com.github.ltprc.gamepal.model.map.block.MovementInfo;
import com.github.ltprc.gamepal.model.map.coordinate.PlanarCoordinate;
import com.github.ltprc.gamepal.model.map.coordinate.WorldCoordinate;
import com.github.ltprc.gamepal.model.creature.NpcBrain;
import com.github.ltprc.gamepal.registry.GlobalDataRegistry;
import com.github.ltprc.gamepal.registry.StaticDataRegistry;
import com.github.ltprc.gamepal.service.PlayerService;
import com.github.ltprc.gamepal.service.UserService;
import com.github.ltprc.gamepal.service.WorldService;
import com.github.ltprc.gamepal.util.BlockUtil;
import com.github.ltprc.gamepal.util.ContentUtil;
import com.github.ltprc.gamepal.util.ErrorUtil;
import com.github.ltprc.gamepal.util.PlayerInfoUtil;
import com.github.ltprc.gamepal.util.SkillUtil;
import com.github.ltprc.gamepal.registry.WorldDataRegistry;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedList;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class NpcManagerImpl implements NpcManager {

    private static final Log logger = LogFactory.getLog(NpcManagerImpl.class);

    @Autowired
    private UserService userService;

    @Autowired
    private MovementManager movementManager;

    @Autowired
    private PlayerService playerService;

    @Autowired
    private BuffManager buffManager;

    @Autowired
    private WorldService worldService;

    @Autowired
    private StaticDataRegistry staticDataRegistry;

    @Autowired
    private ItemManager itemManager;

    @Autowired
    private SceneManager sceneManager;

    @Autowired
    private WorldDataRegistry worldDataRegistry;

    @Autowired
    private GlobalDataRegistry globalDataRegistry;

    @Override
    public Block createCreature(String worldId, final int playerType, final int creatureType, String blockId) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        long timestamp = System.currentTimeMillis();

        WorldCoordinate worldCoordinate = new WorldCoordinate();
        BlockUtil.copyWorldCoordinate(GamePalConstants.DEFAULT_BIRTHPLACE, worldCoordinate);

        BlockInfo blockInfo = BlockFactory.createBlockInfoByCode(BlockConstants.BLOCK_CODE_PLAYER_DEFAULT);

        MovementInfo movementInfo = new MovementInfo();

        Block player = new Block(worldCoordinate, blockInfo, movementInfo);
        player.getBlockInfo().setId(blockId); // Ensure BlockInfo.id matches the map key
        player.getMovementInfo().setFaceDirection(BigDecimal.valueOf(ThreadLocalRandom.current().nextDouble() * 360D));
        PlayerInfo playerInfo = CreatureFactory.createCreatureInstance(playerType, creatureType);
        PlayerInfoUtil.updatePerceptionInfo(playerInfo.getPerceptionInfo(), globalDataRegistry.getWorldInfoMap().get(worldId).getWorldTime());
        buffManager.initializeBuff(playerInfo);
        worldData.getCreatureMap().put(blockId, player);
        worldData.getPlayerInfoMap().put(blockId, playerInfo);
        BagInfo bagInfo = new BagInfo();
        bagInfo.setId(blockId);
        worldData.getBagInfoMap().put(blockId, bagInfo);
        bagInfo = new BagInfo();
        bagInfo.setId(blockId);
        worldData.getPreservedBagInfoMap().put(blockId, bagInfo);
        return player;
    }

    @Override
    public Block putCreature(String worldId, final String blockId, final WorldCoordinate worldCoordinate) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        long timestamp = System.currentTimeMillis();
        Block player = worldData.getCreatureMap().get(blockId);
        PlayerInfo playerInfo = worldData.getPlayerInfoMap().get(blockId);
        BlockUtil.copyWorldCoordinate(worldCoordinate, player.getWorldCoordinate());
        sceneManager.updateBlockAltitude(worldId, player);
        BlockUtil.fixWorldCoordinate(worldData.getRegionMap().get(worldCoordinate.getRegionNo()), player.getWorldCoordinate());
        worldService.expandByCoordinate(worldId, null, player.getWorldCoordinate(),
                playerInfo.getPlayerType() == GamePalConstants.PLAYER_TYPE_HUMAN ? 1 : 0);
        worldService.registerOnline(worldId, blockId, timestamp);
        // Every creature needs flagMap 26/02/07
        worldData.getFlagMap().putIfAbsent(blockId, new boolean[FlagConstants.FLAG_LENGTH]);
        worldData.getFlagMap().get(blockId)[FlagConstants.FLAG_UPDATE_GRIDS] = true;
        userService.addUserIntoWorldMap(blockId, worldId);
        if (GamePalConstants.PLAYER_TYPE_HUMAN == playerInfo.getPlayerType()) {
            String userCode = worldData.getBlockUserCodeMap().get(blockId);
            worldData.getControlInfoMap().putIfAbsent(userCode, new ControlInfo());
        } else {
            NpcBrain npcBrain = generateNpcBrain();
            worldData.getNpcBrainMap().put(blockId, npcBrain);
            JSONObject behaviorRequest = new JSONObject();
            behaviorRequest.put("blockId", blockId);
            behaviorRequest.put("targetBlockId", blockId);
            behaviorRequest.put("behavior", CreatureConstants.NPC_BEHAVIOR_IDLE);
            JSONArray exemptionJsonArray = new JSONArray();
            if (CreatureConstants.CREATURE_TYPE_HUMAN == playerInfo.getCreatureType()) {
                behaviorRequest.put("stance", CreatureConstants.STANCE_AGGRESSIVE);
                exemptionJsonArray.add(false);
                exemptionJsonArray.add(true);
                exemptionJsonArray.add(true);
                exemptionJsonArray.add(false);
            } else {
                setNpcBehaviorAndExemptions(playerInfo.getSkinColor(), behaviorRequest, exemptionJsonArray);
                exemptionJsonArray.add(false);
                exemptionJsonArray.add(true);
            }
            behaviorRequest.put("exemption", exemptionJsonArray);
            changeNpcBehavior(worldId, behaviorRequest);
        }
        return player;
    }

    private void setNpcBehaviorAndExemptions(int skinColor, JSONObject behaviorRequest, JSONArray exemptionJsonArray) {
        switch (skinColor) {
            case CreatureConstants.SKIN_COLOR_PAOFU:
            case CreatureConstants.SKIN_COLOR_MONKEY:
            case CreatureConstants.SKIN_COLOR_FOX:
            case CreatureConstants.SKIN_COLOR_CAT:
            case CreatureConstants.SKIN_COLOR_DOG:
                behaviorRequest.put("stance", CreatureConstants.STANCE_DEFENSIVE);
                break;
            case CreatureConstants.SKIN_COLOR_RACOON:
                behaviorRequest.put("stance", CreatureConstants.STANCE_STAND_GROUND);
                break;
            case CreatureConstants.SKIN_COLOR_FROG:
            case CreatureConstants.SKIN_COLOR_CHICKEN:
            case CreatureConstants.SKIN_COLOR_SHEEP:
            case CreatureConstants.SKIN_COLOR_HORSE:
                behaviorRequest.put("stance", CreatureConstants.STANCE_NO_ATTACK);
                break;
            case CreatureConstants.SKIN_COLOR_POLAR_BEAR:
            case CreatureConstants.SKIN_COLOR_TIGER:
            case CreatureConstants.SKIN_COLOR_WOLF:
            case CreatureConstants.SKIN_COLOR_BOAR:
            default:
                behaviorRequest.put("stance", CreatureConstants.STANCE_AGGRESSIVE);
                break;
        }
        switch (skinColor) {
            case CreatureConstants.SKIN_COLOR_SHEEP:
            case CreatureConstants.SKIN_COLOR_HORSE:
            case CreatureConstants.SKIN_COLOR_FROG:
            case CreatureConstants.SKIN_COLOR_CHICKEN:
                exemptionJsonArray.add(true);
                exemptionJsonArray.add(true);
                break;
            case CreatureConstants.SKIN_COLOR_PAOFU:
            case CreatureConstants.SKIN_COLOR_MONKEY:
            case CreatureConstants.SKIN_COLOR_FOX:
            case CreatureConstants.SKIN_COLOR_CAT:
            case CreatureConstants.SKIN_COLOR_DOG:
            case CreatureConstants.SKIN_COLOR_RACOON:
            case CreatureConstants.SKIN_COLOR_BUFFALO:
                exemptionJsonArray.add(false);
                exemptionJsonArray.add(true);
                break;
            case CreatureConstants.SKIN_COLOR_POLAR_BEAR:
            case CreatureConstants.SKIN_COLOR_TIGER:
            case CreatureConstants.SKIN_COLOR_WOLF:
            case CreatureConstants.SKIN_COLOR_BOAR:
            default:
                exemptionJsonArray.add(false);
                exemptionJsonArray.add(false);
                break;
        }
    }

    private NpcBrain generateNpcBrain() {
        NpcBrain npcBrain = new NpcBrain();
        npcBrain.setExemption(new boolean[]{false, true, true, false}); // Default for all NPC including human and animals
        npcBrain.setBehavior(CreatureConstants.NPC_BEHAVIOR_IDLE);
        npcBrain.setStance(CreatureConstants.STANCE_AGGRESSIVE);
        npcBrain.setGreenQueue(new LinkedList<>());
        npcBrain.setYellowQueue(new LinkedList<>());
        npcBrain.setRedQueue(new LinkedList<>());
        return npcBrain;
    }

    @Override
    public JSONObject changeNpcBehavior(String worldId, JSONObject request) {
        JSONObject rst = ContentUtil.generateRst();
        String npcBlockId = request.getString("blockId");
        if (null == worldId) {
            logger.warn(ErrorUtil.ERROR_1016);
            return rst;
        }
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        Block player = worldData.getCreatureMap().get(npcBlockId);
        Map<String, NpcBrain> npcBrainMap = worldData.getNpcBrainMap();
        NpcBrain npcBrain = npcBrainMap.get(npcBlockId);
        resetNpcBrainQueues(worldId, npcBlockId);
        String targetBlockId = request.getString("targetBlockId");
        WorldCoordinate targetWorldCoordinate = request.getObject("targetWorldCoordinate", WorldCoordinate.class);
        int behavior = request.getInteger("behavior");
        npcBrain.setBehavior(behavior);
        switch (behavior) {
            case CreatureConstants.NPC_BEHAVIOR_IDLE:
                resetNpcBrainQueues(worldId, npcBlockId);
                break;
            case CreatureConstants.NPC_BEHAVIOR_MOVE:
                npcBrain.getGreenQueue().add(targetWorldCoordinate);
                break;
            case CreatureConstants.NPC_BEHAVIOR_PATROL:
                npcBrain.getGreenQueue().add(targetWorldCoordinate);
                npcBrain.getGreenQueue().add(new WorldCoordinate(player.getWorldCoordinate()));
                break;
            case CreatureConstants.NPC_BEHAVIOR_FOLLOW:
                npcBrain.getGreenQueue().add(worldData.getCreatureMap().get(targetBlockId).getWorldCoordinate());
                break;
            default:
                break;
        }
        npcBrain.setStance(request.getInteger("stance"));
        npcBrain.setExemption(new boolean[CreatureConstants.NPC_EXEMPTION_LENGTH]);
        JSONArray exemption = request.getJSONArray("exemption");
        for (int i = 0; i < CreatureConstants.NPC_EXEMPTION_LENGTH; i++) {
            npcBrain.getExemption()[i] = (boolean) exemption.get(i);
        }
        return rst;
    }

    @Override
    public Block putSpecificCreature(String worldId, String blockId, WorldCoordinate worldCoordinate,
                                     final BigDecimal distance, final int playerType, final int creatureType,
                                     final int behavior, final int stance, final boolean[] exemption) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        String npcBlockId = UUID.randomUUID().toString();
        Block player = createCreature(worldId, playerType, creatureType, npcBlockId);
        PlayerInfo playerInfo = worldData.getPlayerInfoMap().get(npcBlockId);
        playerInfo.setPlayerStatus(GamePalConstants.PLAYER_STATUS_RUNNING);
        worldCoordinate.getCoordinate().setX(worldCoordinate.getCoordinate().getX()
                .add(distance.multiply(BigDecimal.valueOf(
                        1 * Math.cos(player.getMovementInfo().getFaceDirection().doubleValue() / 180 * Math.PI)))));
        worldCoordinate.getCoordinate().setY(worldCoordinate.getCoordinate().getY()
                .subtract(distance.multiply(BigDecimal.valueOf(
                        1 * Math.sin(player.getMovementInfo().getFaceDirection().doubleValue() / 180 * Math.PI)))));
        putCreature(worldId, npcBlockId, worldCoordinate);
        JSONObject behaviorRequest = new JSONObject();
        behaviorRequest.put("blockId", npcBlockId);
        behaviorRequest.put("targetBlockId", blockId);
        behaviorRequest.put("behavior", behavior);
        behaviorRequest.put("stance", stance);
        JSONArray exemptionJsonArray = new JSONArray();
        for (int i = 0; i < CreatureConstants.NPC_EXEMPTION_LENGTH; i++) {
            exemptionJsonArray.add(exemption[i]);
        }
        behaviorRequest.put("exemption", exemptionJsonArray);
        changeNpcBehavior(worldId, behaviorRequest);
        return player;
    }

    @Override
    public Block putSpecificCreatureByRole(String worldId, String blockId, WorldCoordinate worldCoordinate,
                                           int role) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        Block player;
        switch (role) {
            case CreatureConstants.NPC_ROLE_PEER:
                player = putSpecificCreature(worldId, blockId, worldCoordinate, BigDecimal.ONE,
                        GamePalConstants.PLAYER_TYPE_NPC, CreatureConstants.CREATURE_TYPE_HUMAN,
                        CreatureConstants.NPC_BEHAVIOR_MOVE, CreatureConstants.STANCE_DEFENSIVE,
                        new boolean[]{false, false, true, false});
                PlayerInfo playerInfo = worldData.getPlayerInfoMap().get(blockId);
                String npcBlockId = player.getBlockInfo().getId();
                playerService.setRelation(worldId, blockId, npcBlockId, CreatureConstants.RELATION_MAX, true, false);
                if (StringUtils.isBlank(playerInfo.getBossBlockId())) {
                    playerService.setMember(worldId, npcBlockId, npcBlockId, blockId,
                            false);
                } else {
                    playerService.setMember(worldId, npcBlockId, npcBlockId,
                            playerInfo.getBossBlockId(), false);
                }
                break;
            case CreatureConstants.NPC_ROLE_MINION:
                player = putSpecificCreature(worldId, blockId, worldCoordinate, BigDecimal.ONE,
                        GamePalConstants.PLAYER_TYPE_NPC, CreatureConstants.CREATURE_TYPE_HUMAN,
                        CreatureConstants.NPC_BEHAVIOR_FOLLOW, CreatureConstants.STANCE_DEFENSIVE,
                        new boolean[]{false, false, true, false});
                String minionBlockId = player.getBlockInfo().getId();
                playerService.setRelation(worldId, blockId, minionBlockId, CreatureConstants.RELATION_MAX, true, false);
                playerService.setMember(worldId, minionBlockId, minionBlockId, blockId, false);
                break;
            default:
            case CreatureConstants.NPC_ROLE_INDIVIDUAL:
                player = putSpecificCreature(worldId, blockId, worldCoordinate, BigDecimal.ONE,
                        GamePalConstants.PLAYER_TYPE_NPC, CreatureConstants.CREATURE_TYPE_HUMAN,
                        CreatureConstants.NPC_BEHAVIOR_IDLE, CreatureConstants.STANCE_DEFENSIVE,
                        new boolean[]{false, false, true, false});
                break;
        }
        return player;
    }

    @Override
    public void updateNpcBrains(String worldId) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        Map<String, Block> creatureMap = worldData.getCreatureMap();
        Map<String, PlayerInfo> playerInfoMap = worldData.getPlayerInfoMap();
        Map<String, NpcBrain> npcBrainMap = worldData.getNpcBrainMap();
        Map<String, BagInfo> bagInfoMap = worldData.getBagInfoMap();
        Map<String, Item> itemMap = staticDataRegistry.getItemMap();
        npcBrainMap.entrySet().stream()
                // Filtered NPCs not detected by human players 24/08/01
                .filter(entry2 -> creatureMap.entrySet().stream()
                        .filter(entry3 -> GamePalConstants.PLAYER_TYPE_HUMAN == worldData.getPlayerInfoMap().get(entry3.getKey()).getPlayerType())
                        .anyMatch(entry3 -> SkillUtil.isSceneDetected(entry3.getValue(),
                                creatureMap.get(entry3.getKey()).getWorldCoordinate(), 1)))
                .filter(entry2 -> playerService.validateActiveness(worldId, entry2.getKey()))
                .forEach(entry2 -> {
                    String npcBlockId = entry2.getKey();
                    Block player = creatureMap.get(npcBlockId);
                    PlayerInfo playerInfo = playerInfoMap.get(npcBlockId);
                    NpcBrain npcBrain = entry2.getValue();
                    // Abandon unloaded weapon 25/01/21
                    BagInfo bagInfo = bagInfoMap.get(npcBlockId);
                    playerInfo.getTools().stream()
                            .filter(itemMap::containsKey)
                            .forEach(toolStr -> {
                                Tool tool = (Tool) itemMap.get(toolStr);
                                if (tool.getSkills().stream().noneMatch(skill ->
                                        bagInfo.getItems().getOrDefault(skill.getAmmoCode(), 0) > 0)) {
                                    itemManager.useItem(worldId, npcBlockId, toolStr, 1);
                                }
                            });
                    // Old targets
                    WorldCoordinate oldWc = npcBrain.getGreenQueue().peek();
                    if (null != oldWc) {
                        BigDecimal distance = BlockUtil.calculatePlanarDistance(
                                worldData.getRegionMap().get(player.getWorldCoordinate().getRegionNo()),
                                player.getWorldCoordinate(), oldWc);
                        if (npcBrain.getBehavior() == CreatureConstants.NPC_BEHAVIOR_PATROL && null != distance
                                && distance.compareTo(CreatureConstants.NPC_ARRIVE_DISTANCE) <= 0) {
                            npcBrain.getGreenQueue().add(npcBrain.getGreenQueue().poll());
                        }
                    }
                    oldWc = npcBrain.getYellowQueue().peek();
                    if (null != oldWc) {
                        BigDecimal distance = BlockUtil.calculatePlanarDistance(
                                worldData.getRegionMap().get(player.getWorldCoordinate().getRegionNo()),
                                player.getWorldCoordinate(), oldWc);
                        if (null == distance || distance.compareTo(CreatureConstants.NPC_ARRIVE_DISTANCE) <= 0) {
                            npcBrain.getYellowQueue().pop();
                        }
                    }
                    Optional<Map.Entry<String, Block>> red = creatureMap.entrySet().stream()
                            .filter(e -> !npcBlockId.equals(e.getKey()))
                            .filter(e -> playerService.validateActiveness(worldId, e.getKey()))
                            .filter(e -> PlayerInfoUtil.checkPerceptionCondition(
                                    worldData.getRegionMap().get(player.getWorldCoordinate().getRegionNo()), player,
                                    worldData.getPlayerInfoMap().get(npcBlockId).getPerceptionInfo(), e.getValue()))
                            .filter(e -> worldData.getPlayerInfoMap().get(npcBlockId).getCreatureType() != CreatureConstants.CREATURE_TYPE_HUMAN
                                    || worldData.getPlayerInfoMap().get(e.getKey()).getCreatureType() != CreatureConstants.CREATURE_TYPE_HUMAN
                                    || (playerService.getRelationMapByBlockId(worldId, npcBlockId).containsKey(e.getKey())
                                    && playerService.getRelationMapByBlockId(worldId, npcBlockId).get(e.getKey()) < 0))
                            .min((e1, e2) -> {
                                BigDecimal distance1 = BlockUtil.calculatePlanarDistance
                                        (worldData.getRegionMap().get(player.getWorldCoordinate().getRegionNo()),
                                                player.getWorldCoordinate(), e1.getValue().getWorldCoordinate());
                                BigDecimal distance2 = BlockUtil.calculatePlanarDistance
                                        (worldData.getRegionMap().get(player.getWorldCoordinate().getRegionNo()),
                                                player.getWorldCoordinate(), e2.getValue().getWorldCoordinate());
                                assert distance1 != null;
                                return distance1.compareTo(distance2);
                            });
                    // Innocent exemption check must be here, otherwise self-defense would not work 24/08/08
                    if (red.isPresent() && !npcBrain.getExemption()[CreatureConstants.NPC_EXEMPTION_INNOCENT]) {
                        String redBlockId = red.get().getKey();
                        prepare2Attack(worldId, npcBlockId, redBlockId);
                    }
                    // Remove not alive element from red queue 24/08/08
                    while (!npcBrain.getRedQueue().isEmpty()
                            && (!playerService.validateActiveness(worldId, npcBrain.getRedQueue().peek().getBlockInfo().getId())
                            || worldData.getPlayerInfoMap().get(npcBrain.getRedQueue().peek().getBlockInfo().getId()).getBuff()[BuffConstants.BUFF_CODE_KNOCKED] != 0)) {
                        npcBrain.getRedQueue().poll();
                    }
                    // Move & Destroy
                    if (!npcBrain.getRedQueue().isEmpty()
                            && SkillUtil.checkSkillTypeAttack(worldData.getPlayerInfoMap().get(npcBlockId))) {
                        hunt(worldId, npcBlockId);
                    } else if (!npcBrain.getYellowQueue().isEmpty()) {
                        JSONObject moveReq = new JSONObject();
                        moveReq.put("blockId", npcBlockId);
                        moveReq.put("wc", npcBrain.getYellowQueue().peek());
                        moveReq.put("stopDistance", CreatureConstants.NPC_ARRIVE_DISTANCE);
                        JSONObject moveResp = runNpcMoveTask(worldId, moveReq);
                    } else if (!npcBrain.getGreenQueue().isEmpty()) {
                        JSONObject moveReq = new JSONObject();
                        moveReq.put("blockId", npcBlockId);
                        moveReq.put("wc", npcBrain.getGreenQueue().peek());
                        moveReq.put("stopDistance", npcBrain.getBehavior() == CreatureConstants.NPC_BEHAVIOR_FOLLOW
                                ? CreatureConstants.NPC_FOLLOW_STOP_DISTANCE : CreatureConstants.NPC_ARRIVE_DISTANCE);
                        JSONObject moveResp = runNpcMoveTask(worldId, moveReq);
                    }
                });
        // Settle NPC speed
//        creatureMap.entrySet().stream()
//                .filter(entry2 -> worldData.getPlayerInfoMap().get(entry2.getKey()).getPlayerType() != GamePalConstants.PLAYER_TYPE_HUMAN)
//                .filter(entry2 -> playerService.validateActiveness(worldId, entry2.getKey()))
//                .forEach(entry2 -> movementManager.settlePlanarSpeed(worldId, entry2.getValue()));
    }

    private boolean checkAttackCondition(final String worldId, final String fromBlockId, final String toBlockId) {
        if (null == worldId) {
            logger.warn(ErrorUtil.ERROR_1016);
            return false;
        }
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        if (!worldData.getCreatureMap().containsKey(toBlockId)) {
            return false;
        }
        if (worldData.getNpcBrainMap().get(fromBlockId).getStance() == CreatureConstants.STANCE_NO_ATTACK) {
            return false;
        }
        if (!SkillUtil.checkSkillTypeAttack(worldData.getPlayerInfoMap().get(fromBlockId))) {
            return false;
        }
        if (worldData.getNpcBrainMap().get(fromBlockId).getExemption()[CreatureConstants.NPC_EXEMPTION_TEAMMATE]
                && StringUtils.equals(worldData.getPlayerInfoMap().get(fromBlockId).getTopBossBlockId(),
                worldData.getPlayerInfoMap().get(toBlockId).getTopBossBlockId())) {
            return false;
        } else if (worldData.getNpcBrainMap().get(fromBlockId).getExemption()[CreatureConstants.NPC_EXEMPTION_SAME_CREATURE]
                && worldData.getPlayerInfoMap().get(fromBlockId).getCreatureType()
                == worldData.getPlayerInfoMap().get(toBlockId).getCreatureType()) {
            return false;
        }
        return true;
    }

    @Override
    public boolean prepare2Attack(String worldId, final String fromBlockId, final String toBlockId) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        Block fromPlayer = worldData.getCreatureMap().get(fromBlockId);
        PlayerInfo playerInfo = worldData.getPlayerInfoMap().get(fromBlockId);
        NpcBrain npcBrain = worldData.getNpcBrainMap().get(fromBlockId);
        if (playerInfo.getPlayerType() == GamePalConstants.PLAYER_TYPE_HUMAN || null == npcBrain) {
            logger.warn(ErrorUtil.ERROR_1039);
            return false;
        }
        if (!checkAttackCondition(worldId, fromBlockId, toBlockId)) {
            return false;
        }
        Block toPlayer = worldData.getCreatureMap().get(toBlockId);
        npcBrain.getRedQueue().add(toPlayer);
        return true;
    }

    private void hunt(String worldId, String npcBlockId) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        Block npcPlayer = worldData.getCreatureMap().get(npcBlockId);
        PlayerInfo playerInfo = worldData.getPlayerInfoMap().get(npcBlockId);
        NpcBrain npcBrain = worldData.getNpcBrainMap().get(npcBlockId);
        BigDecimal distance = BlockUtil.calculatePlanarDistance(
                worldData.getRegionMap().get(npcPlayer.getWorldCoordinate().getRegionNo()), npcPlayer.getWorldCoordinate(),
                npcBrain.getRedQueue().peek().getWorldCoordinate());
        if (null == distance) {
            return;
        }
        BigDecimal stopDistance = playerInfo.getSkills().stream()
                .map(Skill::getRange)
                .max(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO)
                .divide(BigDecimal.valueOf(2), RoundingMode.HALF_UP);
        switch (npcBrain.getStance()) {
            case CreatureConstants.STANCE_DEFENSIVE:
                npcBrain.getYellowQueue().push(new WorldCoordinate(npcPlayer.getWorldCoordinate()));
            case CreatureConstants.STANCE_AGGRESSIVE:
                break;
            case CreatureConstants.STANCE_STAND_GROUND:
                stopDistance = distance;
                break;
            case CreatureConstants.STANCE_NO_ATTACK:
            default:
                return;
        }
        JSONObject moveReq = new JSONObject();
        moveReq.put("blockId", npcBlockId);
        moveReq.put("wc", npcBrain.getRedQueue().peek().getWorldCoordinate());
        moveReq.put("stopDistance", stopDistance);
        JSONObject moveResp = runNpcMoveTask(worldId, moveReq);
        for (int i = 0; i < playerInfo.getSkills().size(); i++) {
            if (playerInfo.getSkills().get(i).getSkillType() == SkillConstants.SKILL_TYPE_ATTACK
                    && distance.compareTo(playerInfo.getSkills().get(i).getRange()) <= 0) {
                playerService.useSkill(worldId, npcBlockId, i, true);
                playerService.useSkill(worldId, npcBlockId, i, false);
            }
        }
    }

    @Override
    public void resetNpcBrainQueues(String worldId, String npcBlockId) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        Map<String, NpcBrain> npcBrainMap = worldData.getNpcBrainMap();
        NpcBrain npcBrain = npcBrainMap.get(npcBlockId);
        if (null != npcBrain) {
            npcBrain.getGreenQueue().clear();
            npcBrain.getYellowQueue().clear();
            npcBrain.getRedQueue().clear();
        }
    }

    private JSONObject runNpcMoveTask(String worldId, JSONObject request) {
        JSONObject rst = ContentUtil.generateRst();
        String npcBlockId = request.getString("blockId");
        WorldCoordinate wc = request.getObject("wc", WorldCoordinate.class);
        if (null == wc) {
            return rst;
        }
        double stopDistance = request.getDouble("stopDistance");
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        Block npcPlayer = worldData.getCreatureMap().get(npcBlockId);
        BigDecimal distance = BlockUtil.calculatePlanarDistance(
                worldData.getRegionMap().get(npcPlayer.getWorldCoordinate().getRegionNo()), npcPlayer.getWorldCoordinate(), wc);
        BigDecimal direction = BlockUtil.calculateAngle(worldData.getRegionMap().get(npcPlayer.getWorldCoordinate().getRegionNo()),
                npcPlayer.getWorldCoordinate(), wc);
        if (null == distance || null == direction) {
            return rst;
        }
        int movementMode = distance.doubleValue() <= stopDistance ? MovementConstants.MOVEMENT_MODE_STAND_GROUND
                : MovementConstants.MOVEMENT_MODE_DEFAULT;
        PlanarCoordinate accelerationCoordinate = new PlanarCoordinate(
                BigDecimal.valueOf(Math.cos(direction.doubleValue() / 180 * Math.PI)),
                BigDecimal.valueOf(-1 * Math.sin(direction.doubleValue() / 180 * Math.PI)));
        movementManager.settleCreatureAcceleration(worldId, npcPlayer, accelerationCoordinate, movementMode);
        return rst;
    }
}
