package com.github.ltprc.gamepal.manager.impl;

import com.github.ltprc.gamepal.config.BlockConstants;
import com.github.ltprc.gamepal.config.BuffConstants;
import com.github.ltprc.gamepal.config.CreatureConstants;
import com.github.ltprc.gamepal.config.GamePalConstants;
import com.github.ltprc.gamepal.config.SkillConstants;
import com.github.ltprc.gamepal.manager.EventManager;
import com.github.ltprc.gamepal.manager.NpcManager;
import com.github.ltprc.gamepal.manager.SceneManager;
import com.github.ltprc.gamepal.model.creature.PlayerInfo;
import com.github.ltprc.gamepal.model.map.block.Block;
import com.github.ltprc.gamepal.model.map.coordinate.WorldCoordinate;
import com.github.ltprc.gamepal.model.map.region.Region;
import com.github.ltprc.gamepal.registry.WorldDataRegistry;
import com.github.ltprc.gamepal.service.PlayerService;
import com.github.ltprc.gamepal.service.WebSocketService;
import com.github.ltprc.gamepal.util.BlockUtil;
import com.github.ltprc.gamepal.util.ErrorUtil;
import com.github.ltprc.gamepal.util.SkillUtil;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;


@Component
public class EventManagerImpl implements EventManager {

    private static final Log logger = LogFactory.getLog(EventManagerImpl.class);
    @Autowired
    private PlayerService playerService;

    @Autowired
    private SceneManager sceneManager;

    @Autowired
    private NpcManager npcManager;

    @Autowired
    private WebSocketService webSocketService;

    @Autowired
    private WorldDataRegistry worldDataRegistry;

    @Override
    public void addEvent(String worldId, int eventCode, String sourceId, WorldCoordinate worldCoordinate) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        Block eventBlock = sceneManager.addOtherBlock(worldId, worldCoordinate, eventCode);
        if (StringUtils.isNotBlank(sourceId)) {
            worldData.getSourceMap().put(eventBlock.getBlockInfo().getId(), sourceId);
        }
        Block fromCreature = worldData.getCreatureMap().getOrDefault(sourceId, eventBlock);
        // Resolve the originating creature's blockId for event tracking
        String fromBlockId;
        if (worldData.getCreatureMap().containsKey(sourceId)) {
            fromBlockId = sourceId;
        } else if (StringUtils.isNotBlank(sourceId) && worldData.getSourceMap().containsKey(eventBlock.getBlockInfo().getId())) {
            String originalSource = worldData.getSourceMap().get(eventBlock.getBlockInfo().getId());
            fromBlockId = worldData.getCreatureMap().containsKey(originalSource) ? originalSource : eventBlock.getBlockInfo().getId();
        } else {
            fromBlockId = eventBlock.getBlockInfo().getId();
        }
        // Unified directions of event block and origin block
        eventBlock.getMovementInfo().setFaceDirection(fromCreature.getMovementInfo().getFaceDirection());
        if (eventBlock.getBlockInfo().getType() == BlockConstants.BLOCK_TYPE_SHOOT) {
            sceneManager.collideBlocks(worldId, fromCreature.getWorldCoordinate(), eventBlock, true);
        }
        activateEvent(worldId, eventBlock, fromCreature, fromBlockId);
    }

    private void activateEvent(String worldId, Block eventBlock, Block fromCreature, String fromBlockId) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        WorldCoordinate worldCoordinate = eventBlock.getWorldCoordinate();
        WorldCoordinate fromWorldCoordinate = fromCreature.getWorldCoordinate();
        if (worldCoordinate.getRegionNo() != fromWorldCoordinate.getRegionNo()) {
            logger.error(ErrorUtil.ERROR_1027);
            return;
        }
        Map<Integer, Region> regionMap = worldData.getRegionMap();
        Region region = regionMap.get(worldCoordinate.getRegionNo());
        List<Block> affectedBlocks = sceneManager.collideBlocks(worldId, fromWorldCoordinate, eventBlock, false);
        switch (eventBlock.getBlockInfo().getCode()) {
            case BlockConstants.BLOCK_CODE_HEAL:
                affectBlock(worldId, eventBlock, fromCreature);
                break;
            case BlockConstants.BLOCK_CODE_MELEE_HIT:
            case BlockConstants.BLOCK_CODE_MELEE_KICK:
            case BlockConstants.BLOCK_CODE_MELEE_SCRATCH:
            case BlockConstants.BLOCK_CODE_MELEE_SMASH:
            case BlockConstants.BLOCK_CODE_MELEE_CLEAVE:
            case BlockConstants.BLOCK_CODE_MELEE_CHOP:
            case BlockConstants.BLOCK_CODE_MELEE_PICK:
            case BlockConstants.BLOCK_CODE_MELEE_STAB:
                affectedBlocks.forEach(target -> affectBlock(worldId, eventBlock, target));
                break;
            case BlockConstants.BLOCK_CODE_SHOOT_HIT:
            case BlockConstants.BLOCK_CODE_SHOOT_ARROW:
            case BlockConstants.BLOCK_CODE_SHOOT_SLUG:
            case BlockConstants.BLOCK_CODE_SHOOT_MAGNUM:
                BigDecimal tailSmokeLength = BlockUtil.calculatePlanarDistance(regionMap.get(
                        worldCoordinate.getRegionNo()), fromWorldCoordinate, worldCoordinate);
                if (null != tailSmokeLength) {
                    int tailSmokeAmount = tailSmokeLength.intValue() * 10 + 1;
                    WorldCoordinate liftedFromWorldCoordinate = new WorldCoordinate(fromWorldCoordinate);
                    liftedFromWorldCoordinate.getCoordinate().setY(liftedFromWorldCoordinate.getCoordinate().getY().subtract(BigDecimal.valueOf(0.5D)));
                    BlockUtil.fixWorldCoordinate(region, liftedFromWorldCoordinate);
                    List<WorldCoordinate> equidistantPoints = BlockUtil.collectEquidistantPoints(
                            regionMap.get(worldCoordinate.getRegionNo()), liftedFromWorldCoordinate,
                            worldCoordinate, tailSmokeAmount);
                    equidistantPoints.forEach(tailSmokeCoordinate ->
                            addEvent(worldId, BlockConstants.BLOCK_CODE_LIGHT_SMOKE, fromBlockId, tailSmokeCoordinate));
                }
                affectedBlocks.forEach(target -> affectBlock(worldId, eventBlock, target));
                updateBullet(worldId, eventBlock, fromCreature, fromBlockId, affectedBlocks);
                if (BlockConstants.BLOCK_CODE_SHOOT_HIT != eventBlock.getBlockInfo().getCode()
                        && BlockConstants.BLOCK_CODE_SHOOT_ARROW != eventBlock.getBlockInfo().getCode()) {
                    WorldCoordinate sparkWc = BlockUtil.locateCoordinateWithDirectionAndDistance(
                            worldData.getRegionMap().get(fromCreature.getWorldCoordinate().getRegionNo()),
                            fromCreature.getWorldCoordinate(),
                            BlockUtil.changeAngle(fromCreature.getMovementInfo().getFaceDirection(), BigDecimal.valueOf(
                                    SkillConstants.SKILL_ANGLE_SHOOT_MAX.doubleValue() * 2
                                            * (ThreadLocalRandom.current().nextDouble() - 0.5D))), SkillConstants.SKILL_RANGE_SPARK_SHORT);
                    addEvent(worldId, BlockConstants.BLOCK_CODE_SPARK_SHORT, fromBlockId, sparkWc);
                }
                break;
            case BlockConstants.BLOCK_CODE_SHOOT_THROW_JUNK:
                affectedBlocks.forEach(target -> affectBlock(worldId, eventBlock, target));
                updateBullet(worldId, eventBlock, fromCreature, fromBlockId, affectedBlocks);
                addEvent(worldId, BlockConstants.BLOCK_CODE_DISINTEGRATE, fromBlockId,
                        eventBlock.getWorldCoordinate());
                break;
            case BlockConstants.BLOCK_CODE_SHOOT_ROCKET:
                tailSmokeLength = BlockUtil.calculatePlanarDistance(regionMap.get(
                        worldCoordinate.getRegionNo()), fromWorldCoordinate, worldCoordinate);
                if (null != tailSmokeLength) {
                    int tailSmokeAmount = tailSmokeLength.intValue() * 10 + 1;
                    WorldCoordinate liftedFromWorldCoordinate = new WorldCoordinate(fromWorldCoordinate);
                    liftedFromWorldCoordinate.getCoordinate().setY(liftedFromWorldCoordinate.getCoordinate().getY().subtract(BigDecimal.valueOf(0.5D)));
                    BlockUtil.fixWorldCoordinate(region, liftedFromWorldCoordinate);
                    List<WorldCoordinate> equidistantPoints = BlockUtil.collectEquidistantPoints(
                            regionMap.get(worldCoordinate.getRegionNo()), liftedFromWorldCoordinate,
                            worldCoordinate, tailSmokeAmount);
                    equidistantPoints.forEach(tailSmokeCoordinate ->
                            addEvent(worldId, BlockConstants.BLOCK_CODE_TAIL_SMOKE, fromBlockId, tailSmokeCoordinate));
                }
                updateBullet(worldId, eventBlock, fromCreature, fromBlockId, affectedBlocks);
                addEvent(worldId, BlockConstants.BLOCK_CODE_EXPLODE, fromBlockId, worldCoordinate);
                break;
            case BlockConstants.BLOCK_CODE_SHOOT_FIRE:
                BigDecimal flameLength = BlockUtil.calculatePlanarDistance(regionMap.get(
                        worldCoordinate.getRegionNo()), fromWorldCoordinate, worldCoordinate);
                if (null != flameLength) {
                    int flameAmount = flameLength.subtract(SkillConstants.SKILL_RANGE_SHOOT_FIRE_MIN).max(BigDecimal.ONE)
                            .multiply(BigDecimal.valueOf(2)).intValue() + 1;
                    List<WorldCoordinate> equidistantPoints = BlockUtil.collectEquidistantPoints(
                            regionMap.get(worldCoordinate.getRegionNo()), fromWorldCoordinate,
                            worldCoordinate, flameAmount).stream()
                            .filter(flameCoordinate -> {
                                BigDecimal distance = BlockUtil.calculatePlanarDistance(regionMap.get(
                                        worldCoordinate.getRegionNo()), fromWorldCoordinate, flameCoordinate);
                                return null != distance && distance.compareTo(BlockConstants.FLAME_FIRE_DISTANCE) > 0;
                            })
                            .collect(Collectors.toList());
                    equidistantPoints.add(worldCoordinate);
                    equidistantPoints.forEach(flameCoordinate ->
                            sceneManager.addOtherBlock(worldId, flameCoordinate, BlockConstants.BLOCK_CODE_FIRE));
                }
                break;
            case BlockConstants.BLOCK_CODE_SHOOT_SPRAY:
                addEvent(worldId, BlockConstants.BLOCK_CODE_SPRAY, fromBlockId, worldCoordinate);
                break;
            case BlockConstants.BLOCK_CODE_EXPLODE:
                sceneManager.setGridBlockCode(worldId, worldCoordinate, BlockConstants.BLOCK_CODE_LAVA);
                affectedBlocks.forEach(block -> affectBlock(worldId, eventBlock, block));
                break;
            case BlockConstants.BLOCK_CODE_CURSE:
                affectedBlocks.stream()
                        .filter(affectedBlock -> affectedBlock.getBlockInfo().getType() == BlockConstants.BLOCK_TYPE_PLAYER)
                        .filter(target -> {
                            String targetBlockId = target.getBlockInfo().getId();
                            return targetBlockId != null && !targetBlockId.equals(worldData.getSourceMap().get(eventBlock.getBlockInfo().getId()));
                        })
                        .filter(target -> BlockUtil.calculateDistance(
                                        worldData.getRegionMap().get(worldCoordinate.getRegionNo()),
                                        worldCoordinate, target.getWorldCoordinate())
                                .compareTo(SkillConstants.SKILL_RANGE_CURSE) < 0)
                        .forEach(worldBlock ->  {
                            String targetBlockId = worldBlock.getBlockInfo().getId();
                            PlayerInfo playerInfo = worldData.getPlayerInfoMap().get(targetBlockId);
                            if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_SAD] != -1) {
                                playerInfo.getBuff()[BuffConstants.BUFF_CODE_SAD] = BuffConstants.BUFF_DEFAULT_FRAME_SAD;
                                playerService.changeVp(worldId, targetBlockId, 0, true);
                            }
                        });
                break;
            case BlockConstants.BLOCK_CODE_CHEER:
                affectedBlocks.stream()
                        .filter(affectedBlock -> affectedBlock.getBlockInfo().getType() == BlockConstants.BLOCK_TYPE_PLAYER)
                        .filter(target -> {
                            String targetBlockId = target.getBlockInfo().getId();
                            return targetBlockId != null && !targetBlockId.equals(worldData.getSourceMap().get(eventBlock.getBlockInfo().getId()));
                        })
                        .filter(target -> BlockUtil.calculateDistance(
                                        worldData.getRegionMap().get(worldCoordinate.getRegionNo()),
                                        worldCoordinate, target.getWorldCoordinate())
                                .compareTo(SkillConstants.SKILL_RANGE_CHEER) < 0)
                        .forEach(worldBlock ->  {
                            String targetBlockId = worldBlock.getBlockInfo().getId();
                            PlayerInfo playerInfo = worldData.getPlayerInfoMap().get(targetBlockId);
                            if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_HAPPY] != -1) {
                                playerInfo.getBuff()[BuffConstants.BUFF_CODE_HAPPY] = BuffConstants.BUFF_DEFAULT_FRAME_HAPPY;
                                playerService.changeVp(worldId, targetBlockId, playerInfo.getVpMax(), true);
                            }
                        });
                break;
            default:
                break;
        }
        addEventNoise(worldId, eventBlock, fromCreature, fromBlockId);
    }

    private void addEventNoise(String worldId, Block eventBlock, Block fromCreature, String fromBlockId) {
        switch (eventBlock.getBlockInfo().getCode()) {
            case BlockConstants.BLOCK_CODE_SHOOT_SLUG:
            case BlockConstants.BLOCK_CODE_SHOOT_MAGNUM:
            case BlockConstants.BLOCK_CODE_SHOOT_ROCKET:
            case BlockConstants.BLOCK_CODE_SHOOT_FIRE:
                addEvent(worldId, BlockConstants.BLOCK_CODE_NOISE, fromBlockId, fromCreature.getWorldCoordinate());
                break;
            case BlockConstants.BLOCK_CODE_EXPLODE:
                addEvent(worldId, BlockConstants.BLOCK_CODE_NOISE, fromBlockId, eventBlock.getWorldCoordinate());
                break;
            default:
                break;
        }
    }

    private void updateBullet(String worldId, Block bulletBlock, Block fromCreature, String fromBlockId, List<Block> affectedBlockList) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        Region region = worldData.getRegionMap().get(bulletBlock.getWorldCoordinate().getRegionNo());
        Integer eventCode = null;
        Optional<Block> targetBlock = affectedBlockList.stream()
                .filter(block -> null != BlockUtil.calculateDistance(region, bulletBlock.getWorldCoordinate(), block.getWorldCoordinate()))
                .min(Comparator.comparing(block -> BlockUtil.calculateDistance(region, bulletBlock.getWorldCoordinate(), block.getWorldCoordinate())));
        switch (bulletBlock.getMovementInfo().getFloorCode()) {
            case BlockConstants.BLOCK_CODE_ROUGH:
            case BlockConstants.BLOCK_CODE_SUBTERRANEAN:
                eventCode = BlockConstants.BLOCK_CODE_SPARK;
                break;
            case BlockConstants.BLOCK_CODE_LAVA:
                eventCode = BlockConstants.BLOCK_CODE_TAIL_SMOKE;
                break;
            case BlockConstants.BLOCK_CODE_SWAMP:
            case BlockConstants.BLOCK_CODE_WATER_SHALLOW:
            case BlockConstants.BLOCK_CODE_WATER_MEDIUM:
            case BlockConstants.BLOCK_CODE_WATER_DEEP:
                eventCode = BlockConstants.BLOCK_CODE_BUBBLE;
                break;
            default:
                eventCode = BlockConstants.BLOCK_CODE_LIGHT_SMOKE;
                break;
        }
        if (targetBlock.isPresent()) {
            switch (targetBlock.get().getBlockInfo().getType()) {
                case BlockConstants.BLOCK_TYPE_PLAYER:
                    eventCode = BlockConstants.BLOCK_CODE_BLEED;
                    break;
                case BlockConstants.BLOCK_TYPE_DROP:
                case BlockConstants.BLOCK_TYPE_TELEPORT:
                case BlockConstants.BLOCK_TYPE_TREE:
                case BlockConstants.BLOCK_TYPE_WALL:
                case BlockConstants.BLOCK_TYPE_FLOOR:
                    eventCode = BlockConstants.BLOCK_CODE_LIGHT_SMOKE;
                    break;
                default:
                    eventCode = BlockConstants.BLOCK_CODE_SPARK;
                    break;
            }
        }
        addEvent(worldId, eventCode, fromBlockId, bulletBlock.getWorldCoordinate());
    }

    @Override
    public void updateEvent(String worldId, Block eventBlock, long timestamp) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        if (eventBlock.getBlockInfo().getFrameMax() == BlockConstants.FRAME_MAX_INFINITE_DEFAULT) {
            return;
        }
        eventBlock.getBlockInfo().setFrame(eventBlock.getBlockInfo().getFrame() + 1);
        webSocketService.resetCachedBlockMapByBlock(worldId, eventBlock.getBlockInfo().getId());
        if (eventBlock.getBlockInfo().getFrame() >= eventBlock.getBlockInfo().getFrameMax()) {
            sceneManager.removeBlock(worldId, eventBlock, false);
            return;
        }
        switch (eventBlock.getBlockInfo().getType()) {
            case BlockConstants.BLOCK_TYPE_EFFECT:
                updateEventLocation(worldId, eventBlock);
                break;
            case BlockConstants.BLOCK_TYPE_PLASMA:
                switch (eventBlock.getBlockInfo().getCode()) {
                    case BlockConstants.BLOCK_CODE_FIRE:
                        // Burn grid
                        if (sceneManager.getGridBlockCode(worldId, eventBlock.getWorldCoordinate()) == BlockConstants.BLOCK_CODE_GRASS
                                || sceneManager.getGridBlockCode(worldId, eventBlock.getWorldCoordinate()) == BlockConstants.BLOCK_CODE_SNOW) {
                            sceneManager.setGridBlockCode(worldId, eventBlock.getWorldCoordinate(), BlockConstants.BLOCK_CODE_DIRT);
                        }
                        // Burn collected blocks
                        List<Block> burntBlocks = sceneManager.collideBlocks(worldId, eventBlock.getWorldCoordinate(),
                                eventBlock, false);
                        burntBlocks.stream()
                                .filter(block -> {
                                    if (block.getBlockInfo().getType() != BlockConstants.BLOCK_TYPE_PLAYER) return true;
                                    String bu = block.getBlockInfo().getId();
                                    return bu != null && playerService.validateActiveness(worldId, bu);
                                })
                                .forEach(targetBlock -> affectBlock(worldId, eventBlock, targetBlock));
                        break;
                    case BlockConstants.BLOCK_CODE_SPRAY:
                        // Extinguish fire
                        List<Block> extinguishedBlocks = sceneManager.collideBlocks(worldId,
                                eventBlock.getWorldCoordinate(), eventBlock, false);
                        extinguishedBlocks.stream()
                                    .filter(block -> block.getBlockInfo().getType() == BlockConstants.BLOCK_TYPE_PLASMA)
                                    .filter(block -> block.getBlockInfo().getCode() == BlockConstants.BLOCK_CODE_FIRE)
//                                    .filter(block -> {
//                                        BigDecimal distance = BlockUtil.calculateDistance(
//                                                worldData.getRegionMap().get(eventBlock.getWorldCoordinate().getRegionNo()),
//                                                eventBlock.getWorldCoordinate(), block.getWorldCoordinate());
//                                        return null != distance && distance.compareTo(BlockConstants.SPRAY_RADIUS) < 0;
//                                    })
                                    .forEach(block -> sceneManager.removeBlock(worldId, block, true));
                        break;
                    default:
                        break;
                }
                break;
        }
    }

    private void updateEventLocation(String worldId, Block eventBlock) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        String fromId = worldData.getSourceMap().containsKey(eventBlock.getBlockInfo().getId())
                ? worldData.getSourceMap().get(eventBlock.getBlockInfo().getId())
                : eventBlock.getBlockInfo().getId();
        if (!worldData.getCreatureMap().containsKey(fromId)) {
            return;
        }
        if (eventBlock.getBlockInfo().getCode() == BlockConstants.BLOCK_CODE_BLOCK
                || eventBlock.getBlockInfo().getCode() == BlockConstants.BLOCK_CODE_HEAL
                || eventBlock.getBlockInfo().getCode() == BlockConstants.BLOCK_CODE_SACRIFICE
                || eventBlock.getBlockInfo().getCode() == BlockConstants.BLOCK_CODE_DECAY) {
            BlockUtil.copyWorldCoordinate(worldData.getCreatureMap().get(fromId).getWorldCoordinate(),
                    eventBlock.getWorldCoordinate());
        }
    }

    @Override
    public void affectBlock(String worldId, Block eventBlock, Block targetBlock) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        int changedHp = SkillUtil.calculateChangedHp(eventBlock.getBlockInfo().getCode(),
                targetBlock.getBlockInfo().getType());
        String targetBlockId = targetBlock.getBlockInfo().getId();
        if (targetBlock.getBlockInfo().getType() == BlockConstants.BLOCK_TYPE_PLAYER
                && changedHp < 0
                && worldData.getPlayerInfoMap().get(targetBlockId).getBuff()[BuffConstants.BUFF_CODE_BLOCKED] != 0) {
            changedHp /= 2;
        }
        if (targetBlock.getBlockInfo().getType() == BlockConstants.BLOCK_TYPE_PLAYER
                && worldData.getPlayerInfoMap().get(targetBlockId).getPlayerType() != GamePalConstants.PLAYER_TYPE_HUMAN
                && !worldData.getNpcBrainMap().get(targetBlockId).getExemption()[CreatureConstants.NPC_EXEMPTION_ALL]) {
            npcManager.prepare2Attack(worldId, targetBlockId, worldData.getSourceMap().get(eventBlock.getBlockInfo().getId()));
        }
        changeHp(worldId, targetBlock, changedHp, false);
    }

    @Override
    public void changeHp(String worldId, Block block, int value, boolean isAbsolute) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        long timestamp = System.currentTimeMillis();
        int oldHp = block.getBlockInfo().getHp().get();
        int newHp = isAbsolute ? value : oldHp + value;
        if (block.getBlockInfo().getType() == BlockConstants.BLOCK_TYPE_PLAYER) {
            Map<String, PlayerInfo> playerInfoMap = worldData.getPlayerInfoMap();
            String blockBlockId = block.getBlockInfo().getId();
            PlayerInfo playerInfo = playerInfoMap.get(blockBlockId);
            if (newHp < oldHp) {
                if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_INVINCIBLE] != 0) {
                    return;
                }
                Region region = worldData.getRegionMap().get(block.getWorldCoordinate().getRegionNo());
                addEvent(worldId, BlockConstants.BLOCK_CODE_BLEED, blockBlockId,
                        BlockUtil.locateCoordinateWithDirectionAndDistance(
                                region, block.getWorldCoordinate(),
                                BigDecimal.valueOf(ThreadLocalRandom.current().nextDouble() * 360),
                                BlockConstants.BLEED_RADIUS_MAX.multiply(
                                        BigDecimal.valueOf(ThreadLocalRandom.current().nextDouble()))));
            } else if (newHp > oldHp) {
                if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_DEAD] != 0
                        || playerInfo.getBuff()[BuffConstants.BUFF_CODE_KNOCKED] != 0) {
                    return;
                }
            }
            block.getBlockInfo().getHp().set(Math.max(0, Math.min(newHp, block.getBlockInfo().getHpMax().get())));
            webSocketService.resetCachedBlockMapByBlock(worldId, block.getBlockInfo().getId());
            if (block.getBlockInfo().getHp().get() <= 0 && playerInfo.getBuff()[BuffConstants.BUFF_CODE_DEAD] == 0) {
                playerService.knockPlayer(worldId, blockBlockId);
            }
        } else {
            if (newHp < oldHp) {
                addEvent(worldId, BlockConstants.BLOCK_CODE_DISINTEGRATE, block.getBlockInfo().getId(), block.getWorldCoordinate());
            }
            block.getBlockInfo().getHp().set(Math.max(0, Math.min(newHp, block.getBlockInfo().getHpMax().get())));
            webSocketService.resetCachedBlockMapByBlock(worldId, block.getBlockInfo().getId());
            if (block.getBlockInfo().getHp().get() <= 0) {
                addEvent(worldId, BlockConstants.BLOCK_CODE_TAIL_SMOKE, block.getBlockInfo().getId(), block.getWorldCoordinate());
                sceneManager.removeBlock(worldId, block, true);
            }
        }
    }

}
