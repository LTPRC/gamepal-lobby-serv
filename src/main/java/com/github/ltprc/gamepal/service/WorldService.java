package com.github.ltprc.gamepal.service;

import com.github.ltprc.gamepal.dto.UserResponse;
import com.github.ltprc.gamepal.model.map.world.WorldInfo;
import com.github.ltprc.gamepal.model.map.coordinate.WorldCoordinate;

import java.util.Map;

public interface WorldService {

    Map<String, WorldInfo> getWorldInfoMap();

    UserResponse addWorld(String worldId);

    UserResponse removeWorld(String worldId);

    void loadItems();

    void loadRecipes();

    void loadStructures();

    void expandByCoordinate(String worldId, WorldCoordinate fromWorldCoordinate, WorldCoordinate toWorldCoordinate,
                            int depth);

    void expandRegion(String worldId, int regionNo);

    void expandScene(String worldId, WorldCoordinate worldCoordinate, int depth);

    void updateWorldTime(String worldId, int increment);

    void registerOnline(String worldId, String id, long timestamp);

    void registerOffline(String worldId, String userCode);
}
