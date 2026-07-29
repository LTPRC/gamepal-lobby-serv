package com.github.ltprc.gamepal.service;

import com.github.ltprc.gamepal.dto.UserResponse;
import com.github.ltprc.gamepal.model.map.world.GameWorld;
import com.github.ltprc.gamepal.model.map.coordinate.WorldCoordinate;

import java.util.Map;

public interface WorldService {

    Map<String, GameWorld> getWorldMap();

    UserResponse addWorld(String worldId);

    UserResponse removeWorld(String worldId);

    void loadItems();

    void loadRecipes();

    void loadStructures();

    void expandByCoordinate(GameWorld world, WorldCoordinate fromWorldCoordinate, WorldCoordinate toWorldCoordinate,
                            int depth);

    void expandRegion(GameWorld world, int regionNo);

    void expandScene(GameWorld world, WorldCoordinate worldCoordinate, int depth);

    void updateWorldTime(GameWorld world, int increment);

    void registerOnline(GameWorld world, String id, long timestamp);

    void registerOffline(GameWorld world, String id);
}
