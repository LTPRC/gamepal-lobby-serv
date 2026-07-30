package com.github.ltprc.gamepal.manager;

import com.github.ltprc.gamepal.dto.UserResponse;

public interface CommandManager {

    UserResponse useCommand(String worldId, String blockId, String commandContent);
}
