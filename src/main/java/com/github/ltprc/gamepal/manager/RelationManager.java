package com.github.ltprc.gamepal.manager;

import java.util.Map;

public interface RelationManager {

    Map<String, Integer> getRelationMap(String worldId, String blockId);

    /**
     * Set relation between two creatures.
     * @return the new relation value, or -1 if no change
     */
    int setRelation(String worldId, String blockId, String nextBlockId, int newRelation, boolean isAbsolute);

    String findTopBossBlockId(String worldId, String blockId);

    /**
     * Set member relationship.
     * @return result code: 0=success, 1=self-styled, 2=cyclic rejected, 3=relation rejected, 4=not subordinate, 5=dismissed
     */
    int setMember(String worldId, String blockId, String blockId1, String blockId2);
}
