package com.github.ltprc.gamepal.manager;

import com.github.ltprc.gamepal.model.item.Junk;

import java.util.Optional;

public interface ItemManager {
    boolean useItem(String worldId, String blockId, String itemNo, int itemAmount);
    boolean getItem(String worldId, String blockId, String itemNo, int itemAmount, boolean isNotified);
    boolean getPreservedItem(String worldId, String blockId, String itemNo, int itemAmount);
    void getInteractedItem(String worldId, String blockId, String itemNo, int itemAmount);
    void recycleItem(String worldId, String blockId, String itemNo, int itemAmount);
    void useRecipe(String worldId, String blockId, String recipeNo, int recipeAmount);
    boolean useTools(String worldId, String blockId, String itemNo);
    boolean useOutfits(String worldId, String blockId, String itemNo);
    boolean useConsumable(String worldId, String blockId, String itemNo, int itemAmount);
    Optional<Junk> peekRandomJunk(String worldId, String blockId);
}
