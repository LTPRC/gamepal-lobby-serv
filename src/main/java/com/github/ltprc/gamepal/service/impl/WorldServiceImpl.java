package com.github.ltprc.gamepal.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.github.ltprc.gamepal.config.BlockConstants;
import com.github.ltprc.gamepal.config.GamePalConstants;
import com.github.ltprc.gamepal.config.ItemConstants;
import com.github.ltprc.gamepal.config.RegionConstants;
import com.github.ltprc.gamepal.dto.UserResponse;
import com.github.ltprc.gamepal.factory.BlockFactory;
import com.github.ltprc.gamepal.factory.RegionFactory;
import com.github.ltprc.gamepal.factory.SceneFactory;
import com.github.ltprc.gamepal.manager.SceneManager;
import com.github.ltprc.gamepal.model.item.Consumable;
import com.github.ltprc.gamepal.model.item.Item;
import com.github.ltprc.gamepal.model.item.Junk;
import com.github.ltprc.gamepal.model.item.Outfit;
import com.github.ltprc.gamepal.model.item.Recipe;
import com.github.ltprc.gamepal.model.item.Tool;
import com.github.ltprc.gamepal.model.map.block.Block;
import com.github.ltprc.gamepal.model.map.coordinate.Coordinate;
import com.github.ltprc.gamepal.model.map.coordinate.IntegerCoordinate;
import com.github.ltprc.gamepal.model.map.coordinate.WorldCoordinate;
import com.github.ltprc.gamepal.model.map.region.Region;
import com.github.ltprc.gamepal.model.map.scene.Scene;
import com.github.ltprc.gamepal.model.map.world.WorldInfo;
import com.github.ltprc.gamepal.registry.GlobalDataRegistry;
import com.github.ltprc.gamepal.registry.StaticDataRegistry;
import com.github.ltprc.gamepal.registry.WorldDataRegistry;
import com.github.ltprc.gamepal.service.UserService;
import com.github.ltprc.gamepal.service.WorldService;
import com.github.ltprc.gamepal.util.ContentUtil;
import com.github.ltprc.gamepal.util.ErrorUtil;
import com.github.ltprc.gamepal.util.RegionUtil;
import com.github.ltprc.gamepal.util.SceneUtil;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.AbstractMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Do not put too many dynamic game logics into this class.
 */
@Service
public class WorldServiceImpl implements WorldService {

    private static final Log logger = LogFactory.getLog(WorldServiceImpl.class);

    @Value("${json.regions}")
    private String regionsPath;

    @Value("${json.items}")
    private String itemsPath;

    @Value("${json.recipes}")
    private String recipesPath;

    @Autowired
    private UserService userService;

    @Autowired
    private SceneManager sceneManager;

    @Autowired
    private StaticDataRegistry staticDataRegistry;

    @Autowired
    private GlobalDataRegistry globalDataRegistry;

    @Autowired
    private WorldDataRegistry worldDataRegistry;

    @Override
    public Map<String, WorldInfo> getWorldInfoMap() {
        return globalDataRegistry.getWorldInfoMap();
    }

    @Override
    public UserResponse addWorld(String worldId) {
        UserResponse rst = UserResponse.success();
        if (globalDataRegistry.getWorldInfoMap().containsKey(worldId)) {
            return UserResponse.error(ErrorUtil.ERROR_1015);
        }
        WorldInfo worldInfo = new WorldInfo();
        worldInfo.setId(worldId);
        initiateWorld(worldInfo);
        globalDataRegistry.getWorldInfoMap().put(worldId, worldInfo);
        return rst;
    }

    @Override
    public UserResponse removeWorld(String worldId) {
        UserResponse rst = UserResponse.success();
        Map<String, WorldInfo> worldInfoMap = globalDataRegistry.getWorldInfoMap();
        WorldInfo worldInfo = worldInfoMap.get(worldId);
        if (null == worldInfo) {
            return UserResponse.error(ErrorUtil.ERROR_1019);
        }
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        worldData.getOnlineMap().forEach((key, value) -> userService.logoff(key, worldId, "", false));
        worldInfoMap.remove(worldId);
        return rst;
    }

    private void initiateWorld(WorldInfo worldInfo) {
        worldInfo.setName("默认世界");
        worldInfo.setWorldTime(ThreadLocalRandom.current().nextInt(GamePalConstants.MAX_WORLD_TIME));
        worldInfo.setWindDirection(BigDecimal.valueOf(ThreadLocalRandom.current().nextDouble() * 360));
        worldInfo.setWindSpeed(BigDecimal.valueOf(ThreadLocalRandom.current().nextDouble()).multiply(GamePalConstants.MAX_WIND_SPEED));

        // WorldDataRegistry initializes all maps internally
        loadScenes(worldInfo.getId());
    }

    private void loadScenes(String worldId) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        JSONArray regions = ContentUtil.jsonFile2JSONArray(regionsPath);
        if (null == regions) {
            logger.error(ErrorUtil.ERROR_1032);
            return;
        }
        for (Object obj : regions) {
            JSONObject region = JSON.parseObject(String.valueOf(obj));
            int regionNo = region.getInteger("regionNo");
            int regionType = region.getInteger("type");
            String regionName =  region.getString("name");
            int height = region.getInteger("height");
            int width = region.getInteger("width");
            Region newRegion = RegionFactory.generateRegion(regionNo, regionType, regionName, width, height,
                    RegionConstants.REGION_RADIUS_DEFAULT, RegionConstants.SCENE_ALTITUDE_DEFAULT);
            worldData.getRegionMap().put(regionNo, newRegion);
            JSONArray scenes = region.getJSONArray("scenes");
            for (Object obj2 : scenes) {
                JSONObject scene = JSON.parseObject(String.valueOf(obj2));
                Scene newScene = SceneFactory.createScene(newRegion, new IntegerCoordinate(scene.getInteger("x"),
                        scene.getInteger("y")), scene.getString("name"));
                SceneUtil.initiateSceneGravitatedStacks(newRegion, newScene);
                newRegion.getScenes().put(newScene.getSceneCoordinate(), newScene);
                // Load specific terrain
                Integer terrain = scene.getInteger("terrain");
                if (null == terrain) {
                    terrain = BlockConstants.BLOCK_CODE_BLACK;
                }
                newRegion.getTerrainMap().put(newScene.getSceneCoordinate(), terrain);
                for (int i = 0; i <= newRegion.getWidth(); i++) {
                    for (int j = 0; j <= newRegion.getHeight(); j++) {
                        newScene.getGrid()[i][j] = terrain;
                    }
                }
                // Collect normal square blocks from map object
                JSONArray map = scene.getJSONArray("map");
                if (null != map && !map.isEmpty()) {
                    for (int i = 0; i < Math.min(height, map.size()); i++) {
                        JSONArray blockRow = map.getJSONArray(i);
                        for (int j = 0; j < Math.min(width, blockRow.size()); j++) {
                            Integer value = blockRow.getInteger(j);
                            WorldCoordinate worldCoordinate = new WorldCoordinate(newRegion.getRegionNo(),
                                    newScene.getSceneCoordinate(),
                                    new Coordinate(BigDecimal.valueOf(j), BigDecimal.valueOf(i), newRegion.getAltitude()));
                            for (int k = 0; k < value / 10000; k++) {
                                sceneManager.addOtherBlock(worldId, worldCoordinate, value % 10000);
                            }
                        }
                    }
                }
                // Collect special blocks from blocks object
                JSONArray blocks = scene.getJSONArray("blocks");
                if (null != blocks && !blocks.isEmpty()) {
                    for (int i = 0; i < blocks.size(); i++) {
                        JSONArray blockRow = blocks.getJSONArray(i);
                        Integer type = blockRow.getInteger(0);
                        WorldCoordinate worldCoordinate = new WorldCoordinate(newRegion.getRegionNo(),
                                newScene.getSceneCoordinate(),
                                new Coordinate(
                                        BigDecimal.valueOf(blockRow.getInteger(2)),
                                        BigDecimal.valueOf(blockRow.getInteger(3)),
                                        newRegion.getAltitude()));
                        Block block;
                        switch (type) {
                            case BlockConstants.BLOCK_TYPE_DROP:
                                block = sceneManager.addDropBlock(worldId, worldCoordinate, new AbstractMap.SimpleEntry<>(blockRow.getString(4), blockRow.getInteger(5)));
                                break;
                            case BlockConstants.BLOCK_TYPE_TELEPORT:
                                Region toRegion = worldData.getRegionMap().get(blockRow.getInteger(4));
                                BigDecimal toAltitude = newRegion.getAltitude();
                                if (null != toRegion) {
                                    toAltitude = toRegion.getAltitude();
                                }
                                block = sceneManager.addTeleportBlock(worldId, worldCoordinate, blockRow.getInteger(1), new WorldCoordinate(blockRow.getInteger(4),
                                        new IntegerCoordinate(blockRow.getInteger(5),
                                                blockRow.getInteger(6)),
                                        new Coordinate(
                                                BigDecimal.valueOf(blockRow.getInteger(7)),
                                                BigDecimal.valueOf(blockRow.getInteger(8)),
                                                toAltitude)));
                                break;
                            default:
                                block = sceneManager.addOtherBlock(worldId, worldCoordinate, blockRow.getInteger(1));
                                break;
                        }
                    }
                }
            }
        }
    }

    @Override
    public void loadItems() {
        JSONArray items = ContentUtil.jsonFile2JSONArray(itemsPath);
        if (null == items) {
            logger.error(ErrorUtil.ERROR_1032);
            return;
        }
        items.forEach(itemObj -> {
            switch (((JSONObject) itemObj).getString("itemNo").charAt(0)) {
                case ItemConstants.ITEM_CHARACTER_TOOL:
                    Tool tool = JSON.parseObject(String.valueOf(itemObj), Tool.class);
                    staticDataRegistry.getItemMap().put(tool.getItemNo(), tool);
                    break;
                case ItemConstants.ITEM_CHARACTER_OUTFIT:
                    Outfit outfit = JSON.parseObject(String.valueOf(itemObj), Outfit.class);
                    staticDataRegistry.getItemMap().put(outfit.getItemNo(), outfit);
                    break;
                case ItemConstants.ITEM_CHARACTER_CONSUMABLE:
                    Consumable consumable = JSON.parseObject(String.valueOf(itemObj), Consumable.class);
                    staticDataRegistry.getItemMap().put(consumable.getItemNo(), consumable);
                    break;
                case ItemConstants.ITEM_CHARACTER_JUNK:
                    Junk junk = JSON.parseObject(String.valueOf(itemObj), Junk.class);
                    staticDataRegistry.getItemMap().put(junk.getItemNo(), junk);
                    break;
                case ItemConstants.ITEM_CHARACTER_MATERIAL:
                case ItemConstants.ITEM_CHARACTER_AMMO:
                case ItemConstants.ITEM_CHARACTER_NOTE:
                case ItemConstants.ITEM_CHARACTER_RECORDING:
                default:
                    Item item = JSON.parseObject(String.valueOf(itemObj), Item.class);
                    staticDataRegistry.getItemMap().put(item.getItemNo(), item);
                    break;
            }
        });
    }

    @Override
    public void loadRecipes() {
        JSONArray recipes = ContentUtil.jsonFile2JSONArray(recipesPath);
        if (null == recipes) {
            logger.error(ErrorUtil.ERROR_1032);
            return;
        }
        recipes.stream()
                .map(recipeObj -> ((JSONObject) recipeObj).toJavaObject(Recipe.class))
                .sorted((recipe1, recipe2) -> StringUtils.compare(recipe1.getRecipeNo(), recipe2.getRecipeNo()))
                .forEach(recipe -> staticDataRegistry.getRecipeMap().put(recipe.getRecipeNo(), recipe));
    }

    @Override
    public void loadStructures() {
        BlockConstants.BLOCK_CODE_TYPE_MAP.keySet()
                .forEach(code -> staticDataRegistry.getStructureMap().put(code, BlockFactory.createStructureByCode(code)));
    }

    @Override
    public void expandByCoordinate(String worldId, WorldCoordinate fromWorldCoordinate,
                                   WorldCoordinate toWorldCoordinate, int depth) {
        boolean isRegionChanged = null == fromWorldCoordinate
                || fromWorldCoordinate.getRegionNo() != toWorldCoordinate.getRegionNo();
        if (isRegionChanged) {
            expandRegion(worldId, toWorldCoordinate.getRegionNo());
        }
        boolean isSceneChanged = isRegionChanged
                || !fromWorldCoordinate.getSceneCoordinate().getX()
                .equals(toWorldCoordinate.getSceneCoordinate().getX())
                || !fromWorldCoordinate.getSceneCoordinate().getY()
                .equals(toWorldCoordinate.getSceneCoordinate().getY());
        if (isSceneChanged) {
            expandScene(worldId, toWorldCoordinate, depth);
        }
    }

    @Override
    public void expandRegion(String worldId, int regionNo) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        Map<Integer, Region> regionMap = worldData.getRegionMap();
        if (!regionMap.containsKey(regionNo)) {
            Region region = RegionFactory.generateRegion(regionNo, RegionConstants.REGION_TYPE_ISLAND,
                    "Auto Region " + regionNo, RegionConstants.SCENE_WIDTH_DEFAULT,
                    RegionConstants.SCENE_HEIGHT_DEFAULT, RegionConstants.REGION_RADIUS_DEFAULT,
                    RegionConstants.SCENE_ALTITUDE_DEFAULT);
            regionMap.put(regionNo, region);
        }
    }

    @Override
    public void expandScene(String worldId, WorldCoordinate worldCoordinate, int depth) {
        if (depth < 0) {
            return;
        }
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        Map<Integer, Region> regionMap = worldData.getRegionMap();
        Region region = regionMap.get(worldCoordinate.getRegionNo());
        for (int i = - depth; i <= depth; i++) {
            for (int j = - depth; j <= depth; j++) {
                IntegerCoordinate sceneCoordinate = new IntegerCoordinate(
                        worldCoordinate.getSceneCoordinate().getX() + i,
                        worldCoordinate.getSceneCoordinate().getY() + j);
                if (RegionUtil.validateSceneCoordinate(region, sceneCoordinate)) {
                    sceneManager.fillScene(worldId, region, sceneCoordinate);
                }
            }
        }
    }

    @Override
    public void updateWorldTime(String worldId, int increment) {
        WorldInfo worldInfo = globalDataRegistry.getWorldInfoMap().get(worldId);
        worldInfo.setWorldTime((worldInfo.getWorldTime() + increment) % GamePalConstants.MAX_WORLD_TIME);
    }

    @Override
    public void registerOnline(String worldId, String userCode, long timestamp) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        worldData.getOnlineMap().put(userCode, timestamp);
    }

    @Override
    public void registerOffline(String worldId, String userCode) {
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        worldData.getOnlineMap().remove(userCode);
    }
}
