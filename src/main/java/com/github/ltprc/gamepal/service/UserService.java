package com.github.ltprc.gamepal.service;

import com.alibaba.fastjson.JSONObject;
import com.github.ltprc.gamepal.dto.UserResponse;
import com.github.ltprc.gamepal.dto.LoginRequest;
import com.github.ltprc.gamepal.dto.LogoffRequest;
import com.github.ltprc.gamepal.dto.RegisterRequest;
import com.github.ltprc.gamepal.dto.CancelAccountRequest;
import com.github.ltprc.gamepal.model.map.world.GameWorld;

public interface UserService {
    UserResponse registerAccount(RegisterRequest request);

    UserResponse cancelAccount(CancelAccountRequest request);

    UserResponse login(LoginRequest request);

    UserResponse logoff(LogoffRequest request);

    UserResponse logoff(String userCode, String token, boolean needToken);

    UserResponse getWorldNames();

    GameWorld getWorldByUserCode(String userCode);

    void addUserIntoWorldMap(String userCode, String worldId);
}
