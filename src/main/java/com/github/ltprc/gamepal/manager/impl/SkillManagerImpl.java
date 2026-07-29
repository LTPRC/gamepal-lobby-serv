package com.github.ltprc.gamepal.manager.impl;

import com.github.ltprc.gamepal.config.BlockConstants;
import com.github.ltprc.gamepal.config.BuffConstants;
import com.github.ltprc.gamepal.config.SkillConstants;
import com.github.ltprc.gamepal.factory.BlockFactory;
import com.github.ltprc.gamepal.manager.EventManager;
import com.github.ltprc.gamepal.manager.ItemManager;
import com.github.ltprc.gamepal.manager.MovementManager;
import com.github.ltprc.gamepal.manager.SceneManager;
import com.github.ltprc.gamepal.manager.SkillManager;
import com.github.ltprc.gamepal.registry.StaticDataRegistry;
import com.github.ltprc.gamepal.service.WorldService;
import com.github.ltprc.gamepal.model.creature.PlayerInfo;
import com.github.ltprc.gamepal.model.creature.Skill;
import com.github.ltprc.gamepal.model.item.Junk;
import com.github.ltprc.gamepal.model.map.block.Block;
import com.github.ltprc.gamepal.model.map.block.BlockInfo;
import com.github.ltprc.gamepal.model.map.block.MovementInfo;
import com.github.ltprc.gamepal.model.map.coordinate.Coordinate;
import com.github.ltprc.gamepal.model.map.coordinate.IntegerCoordinate;
import com.github.ltprc.gamepal.model.map.coordinate.WorldCoordinate;
import com.github.ltprc.gamepal.model.map.region.Region;
import com.github.ltprc.gamepal.model.map.structure.Structure;
import com.github.ltprc.gamepal.model.map.world.GameWorld;
import com.github.ltprc.gamepal.util.BlockUtil;
import com.github.ltprc.gamepal.util.ErrorUtil;
import com.github.ltprc.gamepal.util.SkillUtil;
import com.github.ltprc.gamepal.registry.WorldDataRegistry;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class SkillManagerImpl implements SkillManager {

    private static final Log logger = LogFactory.getLog(SkillManagerImpl.class);
    @Autowired
    private EventManager eventManager;

    @Autowired
    private SceneManager sceneManager;

    @Autowired
    private MovementManager movementManager;

    @Autowired
    private ItemManager itemManager;

    @Autowired
    private WorldService worldService;

    @Autowired
    private StaticDataRegistry staticDataRegistry;

    @Autowired
    private WorldDataRegistry worldDataRegistry;

    @Override
    public boolean executeSkill(GameWorld world, String userCode, int skillNo) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());
        Map<String, Block> creatureMap = worldData.getCreatureMap();
        Map<String, PlayerInfo> playerInfoMap = worldData.getPlayerInfoMap();
        PlayerInfo playerInfo = playerInfoMap.get(userCode);
        Block player = creatureMap.get(userCode);
        Map<Integer, Structure> structureMap = staticDataRegistry.getStructureMap();
        BigDecimal height = structureMap.getOrDefault(player.getBlockInfo().getCode(), Structure.EMPTY)
                .getShape().getRadius().getZ();
        WorldCoordinate bottomWorldCoordinate = new WorldCoordinate(player.getWorldCoordinate());
        WorldCoordinate middleWorldCoordinate = new WorldCoordinate(player.getWorldCoordinate());
        middleWorldCoordinate.getCoordinate().setZ(middleWorldCoordinate.getCoordinate().getZ()
                .add(height.multiply(BigDecimal.valueOf(0.6D))));
        Region region = worldData.getRegionMap().get(player.getWorldCoordinate().getRegionNo());
        double gaussianValue = ThreadLocalRandom.current().nextGaussian();
        BigDecimal direction = player.getMovementInfo().getFaceDirection();
        BigDecimal shakingAngle = BigDecimal.valueOf(gaussianValue * (playerInfo.getPrecisionMax() - playerInfo.getPrecision()) / playerInfo.getPrecisionMax());
        if (playerInfo.getSkills().get(skillNo).getSkillType() == SkillConstants.SKILL_TYPE_ATTACK) {
            // Inline changePrecision: subtract 500, clamped to [0, precisionMax]
            int newPrecision = Math.max(0, Math.min(playerInfo.getPrecision() - 500, playerInfo.getPrecisionMax()));
            playerInfo.setPrecision(newPrecision);
        }
        switch (playerInfo.getSkills().get(skillNo).getSkillCode()) {
            case SkillConstants.SKILL_CODE_BLOCK:
                if (playerInfo.getBuff()[BuffConstants.BUFF_CODE_BLOCKED] != -1) {
                    playerInfo.getBuff()[BuffConstants.BUFF_CODE_BLOCKED] = BuffConstants.BUFF_DEFAULT_FRAME_BLOCKED;
                }
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_BLOCK, userCode, bottomWorldCoordinate);
                break;
            case SkillConstants.SKILL_CODE_HEAL:
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_HEAL, userCode, bottomWorldCoordinate);
                break;
            case SkillConstants.SKILL_CODE_CHEER:
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_CHEER, userCode, bottomWorldCoordinate);
                break;
            case SkillConstants.SKILL_CODE_CURSE:
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_CURSE, userCode, bottomWorldCoordinate);
                break;
            case SkillConstants.SKILL_CODE_MELEE_HIT:
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_SHOCK, userCode, middleWorldCoordinate);
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_MELEE_HIT, userCode,
                        BlockUtil.locateCoordinateWithDirectionAndDistance(region, middleWorldCoordinate,
                                BlockUtil.changeAngle(direction, shakingAngle), playerInfo.getSkills().get(skillNo).getRange()));
                break;
            case SkillConstants.SKILL_CODE_MELEE_KICK:
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_SHOCK, userCode, middleWorldCoordinate);
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_MELEE_KICK, userCode,
                        BlockUtil.locateCoordinateWithDirectionAndDistance(region, middleWorldCoordinate,
                                BlockUtil.changeAngle(direction, shakingAngle), playerInfo.getSkills().get(skillNo).getRange()));
                break;
            case SkillConstants.SKILL_CODE_MELEE_SCRATCH:
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_SHOCK, userCode, middleWorldCoordinate);
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_MELEE_SCRATCH, userCode,
                        BlockUtil.locateCoordinateWithDirectionAndDistance(region, middleWorldCoordinate,
                                BlockUtil.changeAngle(direction, shakingAngle), playerInfo.getSkills().get(skillNo).getRange()));
                break;
            case SkillConstants.SKILL_CODE_MELEE_SMASH:
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_SHOCK, userCode, middleWorldCoordinate);
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_MELEE_SMASH, userCode,
                        BlockUtil.locateCoordinateWithDirectionAndDistance(region, middleWorldCoordinate,
                                BlockUtil.changeAngle(direction, shakingAngle), playerInfo.getSkills().get(skillNo).getRange()));
                break;
            case SkillConstants.SKILL_CODE_MELEE_CLEAVE:
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_SHOCK, userCode, middleWorldCoordinate);
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_MELEE_CLEAVE, userCode,
                        BlockUtil.locateCoordinateWithDirectionAndDistance(region, middleWorldCoordinate,
                                BlockUtil.changeAngle(direction, shakingAngle), playerInfo.getSkills().get(skillNo).getRange()));
                break;
            case SkillConstants.SKILL_CODE_MELEE_CHOP:
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_SHOCK, userCode, middleWorldCoordinate);
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_MELEE_CHOP, userCode,
                        BlockUtil.locateCoordinateWithDirectionAndDistance(region, middleWorldCoordinate,
                                BlockUtil.changeAngle(direction, shakingAngle), playerInfo.getSkills().get(skillNo).getRange()));
                break;
            case SkillConstants.SKILL_CODE_MELEE_PICK:
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_SHOCK, userCode, middleWorldCoordinate);
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_MELEE_PICK, userCode,
                        BlockUtil.locateCoordinateWithDirectionAndDistance(region, middleWorldCoordinate,
                                BlockUtil.changeAngle(direction, shakingAngle), playerInfo.getSkills().get(skillNo).getRange()));
                break;
            case SkillConstants.SKILL_CODE_MELEE_STAB:
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_SHOCK, userCode, middleWorldCoordinate);
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_MELEE_STAB, userCode,
                        BlockUtil.locateCoordinateWithDirectionAndDistance(region, middleWorldCoordinate,
                                BlockUtil.changeAngle(direction, shakingAngle), playerInfo.getSkills().get(skillNo).getRange()));
                break;
            case SkillConstants.SKILL_CODE_SHOOT_HIT:
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_SHOOT_HIT, userCode,
                        BlockUtil.locateCoordinateWithDirectionAndDistance(region, middleWorldCoordinate,
                                BlockUtil.changeAngle(BlockUtil.changeAngle(direction, shakingAngle),
                                        BigDecimal.valueOf(SkillConstants.SKILL_ANGLE_SHOOT_MAX.doubleValue()
                                        * 2 * (ThreadLocalRandom.current().nextDouble() - 0.5D))),
                                playerInfo.getSkills().get(skillNo).getRange()));
                break;
            case SkillConstants.SKILL_CODE_SHOOT_ARROW:
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_SHOOT_ARROW, userCode,
                        BlockUtil.locateCoordinateWithDirectionAndDistance(region, middleWorldCoordinate,
                                BlockUtil.changeAngle(BlockUtil.changeAngle(direction, shakingAngle),
                                        BigDecimal.valueOf(SkillConstants.SKILL_ANGLE_SHOOT_MAX.doubleValue()
                                        * 2 * (ThreadLocalRandom.current().nextDouble() - 0.5D))),
                                playerInfo.getSkills().get(skillNo).getRange()));
                break;
            case SkillConstants.SKILL_CODE_SHOOT_GUN:
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_SHOOT_SLUG, userCode,
                        BlockUtil.locateCoordinateWithDirectionAndDistance(region, middleWorldCoordinate,
                                BlockUtil.changeAngle(BlockUtil.changeAngle(direction, shakingAngle),
                                        BigDecimal.valueOf(SkillConstants.SKILL_ANGLE_SHOOT_MAX.doubleValue()
                                        * 2 * (ThreadLocalRandom.current().nextDouble() - 0.5D))),
                                playerInfo.getSkills().get(skillNo).getRange()));
                break;
            case SkillConstants.SKILL_CODE_SHOOT_SHOTGUN:
                for (int i = 0; i < 10; i++) {
                    eventManager.addEvent(world, BlockConstants.BLOCK_CODE_SHOOT_SLUG, userCode,
                            BlockUtil.locateCoordinateWithDirectionAndDistance(region, middleWorldCoordinate,
                                    BlockUtil.changeAngle(BlockUtil.changeAngle(direction, shakingAngle),
                                            BigDecimal.valueOf(SkillConstants.SKILL_ANGLE_SHOOT_MAX.doubleValue()
                                            * 2 * (ThreadLocalRandom.current().nextDouble() - 0.5D))),
                                    playerInfo.getSkills().get(skillNo).getRange()));
                }
                break;
            case SkillConstants.SKILL_CODE_SHOOT_MAGNUM:
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_SHOOT_MAGNUM, userCode,
                        BlockUtil.locateCoordinateWithDirectionAndDistance(region, middleWorldCoordinate,
                                BlockUtil.changeAngle(BlockUtil.changeAngle(direction, shakingAngle),
                                        BigDecimal.valueOf(SkillConstants.SKILL_ANGLE_SHOOT_MAX.doubleValue()
                                        * 2 * (ThreadLocalRandom.current().nextDouble() - 0.5D))),
                                playerInfo.getSkills().get(skillNo).getRange()));
                break;
            case SkillConstants.SKILL_CODE_SHOOT_ROCKET:
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_SHOOT_ROCKET, userCode,
                        BlockUtil.locateCoordinateWithDirectionAndDistance(region, middleWorldCoordinate,
                                BlockUtil.changeAngle(BlockUtil.changeAngle(direction, shakingAngle),
                                        BigDecimal.valueOf(SkillConstants.SKILL_ANGLE_SHOOT_MAX.doubleValue()
                                        * 2 * (ThreadLocalRandom.current().nextDouble() - 0.5D))),
                                playerInfo.getSkills().get(skillNo).getRange()));
                break;
            case SkillConstants.SKILL_CODE_SHOOT_FIRE:
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_SHOOT_FIRE, userCode,
                        BlockUtil.locateCoordinateWithDirectionAndDistance(region, middleWorldCoordinate,
                                BlockUtil.changeAngle(BlockUtil.changeAngle(direction, shakingAngle),
                                        BigDecimal.valueOf(SkillConstants.SKILL_ANGLE_SHOOT_MAX.doubleValue()
                                        * 2 * (ThreadLocalRandom.current().nextDouble() - 0.5D))),
                                playerInfo.getSkills().get(skillNo).getRange()));
                break;
            case SkillConstants.SKILL_CODE_SHOOT_SPRAY:
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_SHOOT_SPRAY, userCode,
                        BlockUtil.locateCoordinateWithDirectionAndDistance(region, middleWorldCoordinate,
                                BlockUtil.changeAngle(direction, shakingAngle), playerInfo.getSkills().get(skillNo).getRange()));
                break;
            case SkillConstants.SKILL_CODE_SHOOT_THROW_JUNK:
                Optional<Junk> junk = itemManager.peekRandomJunk(world, userCode);
                if (junk.isPresent()) {
                    itemManager.getItem(world, userCode, junk.get().getItemNo(), -1, true);
                    eventManager.addEvent(world, BlockConstants.BLOCK_CODE_SHOOT_THROW_JUNK, userCode,
                            BlockUtil.locateCoordinateWithDirectionAndDistance(region, middleWorldCoordinate,
                                    BlockUtil.changeAngle(direction, shakingAngle), SkillUtil.calculateThrowJunkDistance(junk.get())));
                } else {
                    return false;
                }
                break;
            case SkillConstants.SKILL_CODE_BUILD:
            case SkillConstants.SKILL_CODE_PLOW:
                Optional<BlockInfo> blockInfo1 = playerInfo.getTools().stream()
                        .map(BlockUtil::convertItemNo2BlockInfo)
                        .findFirst();
                if (!blockInfo1.isPresent()) {
                    return false;
                }
                int blockType, gridBlockCode;
                if (playerInfo.getSkills().get(skillNo).getSkillCode() == SkillConstants.SKILL_CODE_BUILD) {
                    blockType = BlockConstants.BLOCK_TYPE_BUILDING;
                    gridBlockCode = BlockConstants.BLOCK_CODE_SUBTERRANEAN;
                } else if (playerInfo.getSkills().get(skillNo).getSkillCode() == SkillConstants.SKILL_CODE_PLOW) {
                    blockType = BlockConstants.BLOCK_TYPE_FARM;
                    gridBlockCode = BlockConstants.BLOCK_CODE_ROUGH;
                } else {
                    return false;
                }
                WorldCoordinate buildingWorldCoordinate = BlockUtil.locateCoordinateWithDirectionAndDistance(region,
                        player.getWorldCoordinate(), direction, playerInfo.getSkills().get(skillNo).getRange());
                IntegerCoordinate integerCoordinate = BlockUtil.convertCoordinate2ClosestIntegerCoordinate(buildingWorldCoordinate);
                buildingWorldCoordinate.setCoordinate(new Coordinate(
                        BigDecimal.valueOf(integerCoordinate.getX()),
                        BigDecimal.valueOf(integerCoordinate.getY()),
                        buildingWorldCoordinate.getCoordinate().getZ()));
                Block fakeBuilding = new Block(buildingWorldCoordinate,
                        BlockFactory.createBlockInfoByCode(blockInfo1.get().getCode()),
                        new MovementInfo());
                if (!sceneManager.checkBlockSpace2Build(world, fakeBuilding)) {
                    return false;
                }
                sceneManager.setGridBlockCode(world, buildingWorldCoordinate, gridBlockCode);
                fakeBuilding = sceneManager.addOtherBlock(world, buildingWorldCoordinate, blockInfo1.get().getCode());
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_TAIL_SMOKE, userCode,
                        fakeBuilding.getWorldCoordinate());
                break;
            case SkillConstants.SKILL_CODE_FISH:
                buildingWorldCoordinate = BlockUtil.locateCoordinateWithDirectionAndDistance(region,
                        player.getWorldCoordinate(), direction, playerInfo.getSkills().get(skillNo).getRange());
                boolean fishingResult = false;
                if (sceneManager.getGridBlockCode(world, buildingWorldCoordinate) == BlockConstants.BLOCK_CODE_WATER_SHALLOW
                        || sceneManager.getGridBlockCode(world, buildingWorldCoordinate) == BlockConstants.BLOCK_CODE_WATER_MEDIUM
                        || sceneManager.getGridBlockCode(world, buildingWorldCoordinate) == BlockConstants.BLOCK_CODE_WATER_DEEP) {
                    fishingResult = goFishing(world, userCode);
                    eventManager.addEvent(world, BlockConstants.BLOCK_CODE_SPRAY, userCode, buildingWorldCoordinate);
                } else {
                    eventManager.addEvent(world, BlockConstants.BLOCK_CODE_LIGHT_SMOKE, userCode, buildingWorldCoordinate);
                }
                if (!fishingResult) {
                    return false;
                }
                break;
            case SkillConstants.SKILL_CODE_SHOVEL:
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_MELEE_SMASH, userCode,
                        BlockUtil.locateCoordinateWithDirectionAndDistance(region, middleWorldCoordinate,
                                BlockUtil.changeAngle(direction, shakingAngle), playerInfo.getSkills().get(skillNo).getRange()));
                buildingWorldCoordinate = BlockUtil.locateCoordinateWithDirectionAndDistance(region,
                        player.getWorldCoordinate(), direction, playerInfo.getSkills().get(skillNo).getRange());
                if (sceneManager.getGridBlockCode(world, buildingWorldCoordinate) != BlockConstants.BLOCK_CODE_DIRT) {
                    sceneManager.setGridBlockCode(world, buildingWorldCoordinate, BlockConstants.BLOCK_CODE_DIRT);
                } else {
                    sceneManager.setGridBlockCode(world, buildingWorldCoordinate, BlockConstants.BLOCK_CODE_WATER_SHALLOW);
                }
                break;
            case SkillConstants.SKILL_CODE_DODGE:
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_LIGHT_SMOKE, userCode, bottomWorldCoordinate);
                movementManager.settleAcceleration(world, player, BlockUtil.locateCoordinateWithDirectionAndDistance(
                        new Coordinate(), BlockUtil.changeAngle(direction, BigDecimal.valueOf(180)),
                        BlockConstants.DODGE_RADIUS), null, null);
//                movementManager.settleSpeed(world, player);
                player.getMovementInfo().setFaceDirection(direction);
                break;
            case SkillConstants.SKILL_CODE_LAY_MINE:
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_MINE, userCode,
                        BlockUtil.locateCoordinateWithDirectionAndDistance(region, bottomWorldCoordinate,
                                BlockUtil.changeAngle(direction, shakingAngle), playerInfo.getSkills().get(skillNo).getRange()));
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_LIGHT_SMOKE, userCode,
                        BlockUtil.locateCoordinateWithDirectionAndDistance(region, bottomWorldCoordinate,
                                BlockUtil.changeAngle(direction, shakingAngle), playerInfo.getSkills().get(skillNo).getRange()));
                break;
            case SkillConstants.SKILL_CODE_LAY_BARRIER:
                sceneManager.addOtherBlock(world,
                        BlockUtil.locateCoordinateWithDirectionAndDistance(region, bottomWorldCoordinate,
                                BlockUtil.changeAngle(direction, shakingAngle), playerInfo.getSkills().get(skillNo).getRange()),
                        BlockConstants.BLOCK_CODE_ASH_PILE);
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_LIGHT_SMOKE, userCode,
                        BlockUtil.locateCoordinateWithDirectionAndDistance(region, bottomWorldCoordinate,
                                BlockUtil.changeAngle(direction, shakingAngle), playerInfo.getSkills().get(skillNo).getRange()));
                break;
            case SkillConstants.SKILL_CODE_LAY_WIRE_NETTING:
                sceneManager.addOtherBlock(world,
                        BlockUtil.locateCoordinateWithDirectionAndDistance(region, bottomWorldCoordinate,
                                BlockUtil.changeAngle(direction, shakingAngle), playerInfo.getSkills().get(skillNo).getRange()),
                        BlockConstants.BLOCK_CODE_WIRE_NETTING);
                eventManager.addEvent(world, BlockConstants.BLOCK_CODE_LIGHT_SMOKE, userCode,
                        BlockUtil.locateCoordinateWithDirectionAndDistance(region, bottomWorldCoordinate,
                                BlockUtil.changeAngle(direction, shakingAngle), playerInfo.getSkills().get(skillNo).getRange()));
                break;
            default:
                break;
        }
        return true;
    }

    private boolean goFishing(GameWorld world, String userCode) {
        int randomValue = ThreadLocalRandom.current().nextInt(100);
        if (randomValue < 5) {
            itemManager.getItem(world, userCode, "c035", 1, true);
        } else if (randomValue < 10) {
            itemManager.getItem(world, userCode, "m006", 1, true);
        } else if (randomValue < 12) {
            itemManager.getItem(world, userCode, "j082", 1, true);
        } else if (randomValue < 15) {
            itemManager.getItem(world, userCode, "j126", 1, true);
        } else if (randomValue < 18) {
            itemManager.getItem(world, userCode, "j135", 1, true);
        } else if (randomValue < 20) {
            itemManager.getItem(world, userCode, "j145", 1, true);
        } else if (randomValue < 22) {
            itemManager.getItem(world, userCode, "j191", 1, true);
        } else {
            return false;
        }
        return true;
    }
}
