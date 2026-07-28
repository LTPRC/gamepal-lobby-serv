package com.github.ltprc.gamepal.manager;

import com.github.ltprc.gamepal.dto.GameResponse;

public interface CommandManager {

    GameResponse useCommand(String userCode, String commandContent);
}
