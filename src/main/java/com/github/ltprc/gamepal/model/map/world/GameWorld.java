package com.github.ltprc.gamepal.model.map.world;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Lightweight world identity object.
 * Holds world properties (id, name, worldTime, etc.) inherited from GameWorldInfo.
 * All runtime map data is managed by {@link com.github.ltprc.gamepal.registry.WorldDataRegistry}.
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class GameWorld extends GameWorldInfo {
}
