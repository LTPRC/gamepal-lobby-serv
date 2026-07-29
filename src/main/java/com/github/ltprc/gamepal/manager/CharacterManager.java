package com.github.ltprc.gamepal.manager;

public interface CharacterManager {
    void changeVp(String worldId, String userCode, int value, boolean isAbsolute);
    void changeHunger(String worldId, String userCode, int value, boolean isAbsolute);
    void changeThirst(String worldId, String userCode, int value, boolean isAbsolute);
    void changePrecision(String worldId, String userCode, int value, boolean isAbsolute);
    void addExp(String worldId, String userCode, int expVal);
    void updateSkillsByTool(String worldId, String userCode);
    void destroyPlayer(String worldId, String userCode);
}
