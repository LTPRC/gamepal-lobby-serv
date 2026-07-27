package com.github.ltprc.gamepal.model.creature;

import com.github.ltprc.gamepal.config.MovementConstants;
import com.github.ltprc.gamepal.config.SkillConstants;
import com.github.ltprc.gamepal.model.map.coordinate.PlanarCoordinate;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ControlInfo {
    private PlanarCoordinate acceleration = new PlanarCoordinate();
    private int movementMode = MovementConstants.MOVEMENT_MODE_DEFAULT;
    private boolean[] skills = new boolean[SkillConstants.SKILL_LENGTH];
}
