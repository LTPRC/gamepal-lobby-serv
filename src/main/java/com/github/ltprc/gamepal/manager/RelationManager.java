package com.github.ltprc.gamepal.manager;

import com.github.ltprc.gamepal.model.map.world.GameWorld;

import java.util.Map;

public interface RelationManager {

    Map<String, Integer> getRelationMap(GameWorld world, String userCode);

    /**
     * Set relation between two creatures.
     * @return the new relation value, or -1 if no change
     */
    int setRelation(GameWorld world, String userCode, String nextUserCode, int newRelation, boolean isAbsolute);

    String findTopBossId(GameWorld world, String userCode);

    /**
     * Set member relationship.
     * @return result code: 0=success, 1=self-styled, 2=cyclic rejected, 3=relation rejected, 4=not subordinate, 5=dismissed
     */
    int setMember(GameWorld world, String userCode, String userCode1, String userCode2);
}
