package com.github.ltprc.gamepal.manager;

import com.github.ltprc.gamepal.model.map.world.GameWorld;

public interface SkillManager {

    /**
     * Execute a skill action (combat, building, fishing, etc.)
     * @param world the game world
     * @param userCode the creature executing the skill
     * @param skillNo the skill index
     * @return true if the skill was successfully executed
     */
    boolean executeSkill(GameWorld world, String userCode, int skillNo);
}
