package com.github.ltprc.gamepal.manager;

public interface CombatManager {

    void knockPlayer(String worldId, String blockId);

    void killPlayer(String worldId, String blockId);

    void pullPlayer(String worldId, String fromBlockId, String toBlockId);

    void revivePlayer(String worldId, String blockId);

    void addPlayerTrophy(String worldId, String blockId, boolean hasTrophy);
}
