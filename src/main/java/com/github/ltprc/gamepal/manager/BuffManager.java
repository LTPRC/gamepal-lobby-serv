package com.github.ltprc.gamepal.manager;

import com.github.ltprc.gamepal.model.creature.PlayerInfo;

public interface BuffManager {

    void updateBuffTime(String worldId, String userCode);

    void checkBuff(String worldId, String userCode);

    void resetBuff(PlayerInfo playerInfo);

    void initializeBuff(PlayerInfo playerInfo);
}
