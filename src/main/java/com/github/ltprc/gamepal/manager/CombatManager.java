package com.github.ltprc.gamepal.manager;

import com.github.ltprc.gamepal.model.map.world.GameWorld;

public interface CombatManager {

    void knockPlayer(GameWorld world, String userCode);

    void killPlayer(GameWorld world, String userCode);

    void pullPlayer(GameWorld world, String fromUserCode, String toUserCode);

    void revivePlayer(GameWorld world, String userCode);

    void addPlayerTrophy(GameWorld world, String userCode, boolean hasTrophy);
}
