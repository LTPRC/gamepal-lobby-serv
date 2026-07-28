package com.github.ltprc.gamepal.service;

import com.github.ltprc.gamepal.dto.UserResponse;
import com.github.ltprc.gamepal.terminal.GameTerminal;

public interface StateMachineService {

    UserResponse gameTerminalState(GameTerminal gameTerminal);

    UserResponse gameTerminalInput(GameTerminal gameTerminal, String input);

    UserResponse lasVegasState(GameTerminal gameTerminal);

    UserResponse lasVegasInput(GameTerminal gameTerminal, String input);
}
