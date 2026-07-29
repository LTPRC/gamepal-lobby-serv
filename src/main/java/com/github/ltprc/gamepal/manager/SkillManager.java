package com.github.ltprc.gamepal.manager;

public interface SkillManager {

    /**
     * Execute a skill action (combat, building, fishing, etc.)
     * @param worldId the game world ID
     * @param userCode the creature executing the skill
     * @param skillNo the skill index
     * @return true if the skill was successfully executed
     */
    boolean executeSkill(String worldId, String userCode, int skillNo);
}
