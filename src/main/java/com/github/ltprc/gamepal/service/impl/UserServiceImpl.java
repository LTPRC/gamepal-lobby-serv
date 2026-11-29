package com.github.ltprc.gamepal.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import com.alibaba.fastjson.JSONArray;
import com.github.ltprc.gamepal.config.CreatureConstants;
import com.github.ltprc.gamepal.config.GamePalConstants;
import com.github.ltprc.gamepal.config.ItemConstants;
import com.github.ltprc.gamepal.config.MissionConstants;
import com.github.ltprc.gamepal.dto.CancelAccountRequest;
import com.github.ltprc.gamepal.dto.UserResponse;
import com.github.ltprc.gamepal.dto.LoginRequest;
import com.github.ltprc.gamepal.dto.RegisterRequest;
import com.github.ltprc.gamepal.manager.ItemManager;
import com.github.ltprc.gamepal.manager.NpcManager;
import com.github.ltprc.gamepal.model.external.QwenResponse;
import com.github.ltprc.gamepal.model.creature.MissionInfo;
import com.github.ltprc.gamepal.model.map.block.Block;
import com.github.ltprc.gamepal.model.map.world.WorldInfo;
import com.github.ltprc.gamepal.service.PlayerService;
import com.github.ltprc.gamepal.service.UserService;
import com.github.ltprc.gamepal.service.WebService;
import com.github.ltprc.gamepal.service.WorldService;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.github.ltprc.gamepal.repository.entity.UserInfo;
import com.github.ltprc.gamepal.repository.UserInfoRepository;
import com.github.ltprc.gamepal.util.ErrorUtil;

import com.github.ltprc.gamepal.registry.GlobalDataRegistry;
import com.github.ltprc.gamepal.registry.StaticDataRegistry;
import com.github.ltprc.gamepal.registry.WorldDataRegistry;
@Service
public class UserServiceImpl implements UserService {

    private static final Log logger = LogFactory.getLog(UserServiceImpl.class);

    @Autowired
    private PlayerService playerService;

    @Autowired
    private WorldService worldService;

    @Autowired
    private WebService webService;

    @Autowired
    private UserInfoRepository userInfoRepository;

    @Autowired
    private NpcManager npcManager;

    @Autowired
    private ItemManager itemManager;

    @Autowired
    private WorldDataRegistry worldDataRegistry;

    @Autowired
    private GlobalDataRegistry globalDataRegistry;

    @Autowired
    private StaticDataRegistry staticDataRegistry;

    @Override
    @Transactional
    public UserResponse registerAccount(RegisterRequest request) {
        UserResponse rst = UserResponse.success();

        UserInfo userInfo = new UserInfo();
        String userCode = UUID.randomUUID().toString();
        if (!userInfoRepository.queryUserInfoByUserCode(userCode).isEmpty()) {
            return UserResponse.error(ErrorUtil.ERROR_1001);
        }
        String username = request.getUsername();
        userInfo.setUsername(username);
        String password = request.getPassword();
        userInfo.setPassword(password);

        if (!userInfoRepository.queryUserInfoByUsername(username).isEmpty()) {
            return UserResponse.error(ErrorUtil.ERROR_1004);
        }
        userInfo.setUserCode(userCode);
        userInfo.setStatus(0);
        LocalDateTime now = LocalDateTime.now();
        userInfo.setTimeCreated(now);
        userInfo.setTimeUpdated(now);
        userInfoRepository.save(userInfo);

        rst.put("userCode", userCode);
        return rst;
    }

    @Override
    @Transactional
    public UserResponse cancelAccount(CancelAccountRequest request) {
        UserResponse rst = UserResponse.success();
        String userCode = request.getUserCode();
        userInfoRepository.deleteUserInfoByUserCode(userCode);

        rst.put("userCode", userCode);
        return rst;
    }

    @Override
    @Transactional
    public UserResponse login(LoginRequest request) {
        UserResponse rst = UserResponse.success();
        String username = request.getUsername();
        String password = request.getPassword();
        String worldId = request.getWorldId();
        if (StringUtils.isBlank(worldId)) {
            return UserResponse.error(ErrorUtil.ERROR_1016);
        }
        List<UserInfo> userInfoList = userInfoRepository.queryUserInfoByUsernameAndPassword(username, password);
        if (userInfoList.isEmpty()) {
            return UserResponse.error(ErrorUtil.ERROR_1005);
        }
        String userCode = userInfoList.get(0).getUserCode();
        WorldInfo worldInfo = worldService.getWorldInfoMap().get(worldId);
        if (null == worldInfo) {
            return UserResponse.error(ErrorUtil.ERROR_1016);
        }
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        String blockId = worldData.getUserBlockIdMap().get(userCode);
        if (blockId == null || !worldData.getCreatureMap().containsKey(blockId)) {
            // Initialize creature info (re-create if creature was removed from map)
            String newBlockId = UUID.randomUUID().toString();
            npcManager.createCreature(worldId, GamePalConstants.PLAYER_TYPE_HUMAN,
                    CreatureConstants.CREATURE_TYPE_HUMAN, newBlockId);
            blockId = newBlockId;
            worldData.getUserBlockIdMap().put(userCode, blockId);
            worldData.getBlockUserCodeMap().put(blockId, userCode);
            worldData.getPlayerInfoMap().get(blockId).setTopBossBlockId(blockId);
        }
        Block player = worldData.getCreatureMap().get(blockId);
        npcManager.putCreature(worldId, blockId, player.getWorldCoordinate());
        final String finalBlockId = blockId;
        if (worldData.getPlayerInfoMap().get(blockId).getPlayerStatus() == GamePalConstants.PLAYER_STATUS_INIT) {
            // Initialize items
            staticDataRegistry.getItemMap().keySet()
                    .forEach(itemNo -> {
                        switch (itemNo.charAt(0)) {
                            case ItemConstants.ITEM_CHARACTER_TOOL:
                            case ItemConstants.ITEM_CHARACTER_OUTFIT:
                                itemManager.getItem(worldId, finalBlockId, itemNo, 1, false);
                                break;
                            case ItemConstants.ITEM_CHARACTER_CONSUMABLE:
                                itemManager.getItem(worldId, finalBlockId, itemNo, 5, false);
                                break;
                            case ItemConstants.ITEM_CHARACTER_AMMO:
                                itemManager.getItem(worldId, finalBlockId, itemNo, 10, false);
                                break;
                            default:
                                break;
                        }
                    });
            // Initialize missions
            webService.callQwenApiAsync("qwen-plus",
                            "严格按照JSON数组的结构生成随机1到5个字符串，内容是编造的游戏任务条目。")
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
                                .ifPresent(qwenResponseList -> {
                                    try {
                                        List<MissionInfo> missions = qwenResponseList.stream()
                                                .map(content -> new MissionInfo(MissionConstants.MISSION_STATUS_INITIATED, content))
                                                .collect(Collectors.toList());
                                        worldData.getPlayerInfoMap().get(finalBlockId).getMissions().addAll(missions);
                                    } catch (NumberFormatException e) {
                                        logger.error(ErrorUtil.ERROR_1046 + "userCode: " + userCode);
                                        return;
                                    }
                                });
                    })
                    .exceptionally(throwable -> {
                        logger.error(ErrorUtil.ERROR_1044 + " message: " + throwable.getMessage());
                        return null;
                    });
        }
        long timestamp = System.currentTimeMillis();
        worldService.registerOnline(worldId, userCode, timestamp);
        // Update online token
        String token = UUID.randomUUID().toString();
        worldData.getTokenMap().put(blockId, token);
        addUserIntoWorldMap(userCode, worldId);
        rst.put("userCode", userCode);
        rst.put("token", worldData.getTokenMap().get(blockId));
        return rst;
    }

    @Override
    @Transactional
    public UserResponse logoff(String id, String worldId, String token, boolean needToken) {
        UserResponse rst = UserResponse.success();
        if (null == worldId) {
            return UserResponse.error(ErrorUtil.ERROR_1018);
        }
        if (StringUtils.isBlank(id)) {
            return needToken ? UserResponse.error(ErrorUtil.ERROR_1006) : rst;
        }
        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        // Callers pass either userCode (REST/timeout) or blockId (WS close/despawn); normalize once here.
        String userCode;
        String blockId;
        if (worldData.getUserBlockIdMap().containsKey(id)) {
            userCode = id;
            blockId = worldData.getUserBlockIdMap().get(userCode);
        } else if (worldData.getBlockUserCodeMap().containsKey(id)) {
            blockId = id;
            userCode = worldData.getBlockUserCodeMap().get(blockId);
        } else {
            return needToken ? UserResponse.error(ErrorUtil.ERROR_1006) : rst;
        }
        if (needToken && (null == token || !token.equals(worldData.getTokenMap().get(blockId)))) {
            return UserResponse.error(ErrorUtil.ERROR_1006);
        }
        worldService.registerOffline(worldId, userCode);
        globalDataRegistry.getMessageMap().remove(userCode);
        return rst;
    }

    @Override
    public UserResponse getWorldNames() {
        UserResponse rst = UserResponse.success();
        JSONArray worldNames = new JSONArray();
        worldService.getWorldInfoMap().values().stream().map(worldInfo -> {
            JSONObject worldName = new JSONObject();
            worldName.put("id", worldInfo.getId());
            worldName.put("name", worldInfo.getName());
            return worldName;
        }).forEach(worldNames::add);
        rst.put("worldNames", worldNames);
        return rst;
    }

    @Override
    public String getWorldIdByUserCode(String userCode) {
        String worldId = globalDataRegistry.getUserWorldMap().get(userCode);
        if (worldId == null || !globalDataRegistry.getWorldInfoMap().containsKey(worldId)) {
            logger.error(ErrorUtil.ERROR_1016 + "userCode: " + userCode);
            return null;
        }
        return worldId;
    }

    @Override
    public void addUserIntoWorldMap(String userCode, String worldId) {
        globalDataRegistry.getUserWorldMap().put(userCode, worldId);
    }
}
