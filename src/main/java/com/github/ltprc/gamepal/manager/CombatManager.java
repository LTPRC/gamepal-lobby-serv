package com.github.ltprc.gamepal.manager;

public interface CombatManager {

    void knockPlayer(String worldId, String userCode);

    void killPlayer(String worldId, String userCode);

    void pullPlayer(String worldId, String fromUserCode, String toUserCode);

    void revivePlayer(String worldId, String userCode);

    void addPlayerTrophy(String worldId, String userCode, boolean hasTrophy);
}
