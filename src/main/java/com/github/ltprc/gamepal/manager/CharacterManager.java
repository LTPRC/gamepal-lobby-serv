package com.github.ltprc.gamepal.manager;

import com.github.ltprc.gamepal.model.map.world.GameWorld;

public interface CharacterManager {
    void changeVp(GameWorld world, String userCode, int value, boolean isAbsolute);
    void changeHunger(GameWorld world, String userCode, int value, boolean isAbsolute);
    void changeThirst(GameWorld world, String userCode, int value, boolean isAbsolute);
    void changePrecision(GameWorld world, String userCode, int value, boolean isAbsolute);
    void addExp(GameWorld world, String userCode, int expVal);
    void updateSkillsByTool(GameWorld world, String userCode);
    void destroyPlayer(GameWorld world, String userCode);
}
