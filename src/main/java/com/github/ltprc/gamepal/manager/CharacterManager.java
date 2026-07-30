package com.github.ltprc.gamepal.manager;

public interface CharacterManager {
    void changeVp(String worldId, String blockId, int value, boolean isAbsolute);
    void changeHunger(String worldId, String blockId, int value, boolean isAbsolute);
    void changeThirst(String worldId, String blockId, int value, boolean isAbsolute);
    void changePrecision(String worldId, String blockId, int value, boolean isAbsolute);
    void addExp(String worldId, String blockId, int expVal);
    void updateSkillsByTool(String worldId, String blockId);
    void destroyPlayer(String worldId, String blockId);
}
