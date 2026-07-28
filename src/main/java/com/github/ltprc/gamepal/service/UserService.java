package com.github.ltprc.gamepal.service;

import com.github.ltprc.gamepal.dto.GameResponse;
import com.github.ltprc.gamepal.dto.LoginRequest;
import com.github.ltprc.gamepal.dto.LogoffRequest;
import com.github.ltprc.gamepal.dto.RegisterRequest;
import com.github.ltprc.gamepal.dto.CancelAccountRequest;
import com.github.ltprc.gamepal.model.map.world.GameWorld;

public interface UserService {
    GameResponse registerAccount(RegisterRequest request);

    GameResponse cancelAccount(CancelAccountRequest request);

    GameResponse login(LoginRequest request);

    GameResponse logoff(LogoffRequest request);

    GameResponse logoff(String userCode, String token, boolean needToken);

    GameResponse getWorldNames();

    GameWorld getWorldByUserCode(String userCode);

    void addUserIntoWorldMap(String userCode, String worldId);
}
