package com.github.ltprc.gamepal.registry;

import com.github.ltprc.gamepal.model.item.Item;
import com.github.ltprc.gamepal.model.item.Recipe;
import com.github.ltprc.gamepal.model.map.structure.Structure;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class StaticDataRegistry {

    private final Map<String, Item> itemMap = new ConcurrentHashMap<>();
    private final Map<String, Recipe> recipeMap = new ConcurrentHashMap<>();
    private final Map<Integer, Structure> structureMap = new ConcurrentHashMap<>();

    public Map<String, Item> getItemMap() {
        return itemMap;
    }

    public Map<String, Recipe> getRecipeMap() {
        return recipeMap;
    }

    public Map<Integer, Structure> getStructureMap() {
        return structureMap;
    }
}
