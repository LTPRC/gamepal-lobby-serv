package com.github.ltprc.gamepal.service;

import com.github.ltprc.gamepal.dto.GameResponse;
import com.github.ltprc.gamepal.terminal.GameTerminal;

public interface StateMachineService {

    GameResponse gameTerminalState(GameTerminal gameTerminal);

    GameResponse gameTerminalInput(GameTerminal gameTerminal, String input);

    GameResponse lasVegasState(GameTerminal gameTerminal);

    GameResponse lasVegasInput(GameTerminal gameTerminal, String input);
}
