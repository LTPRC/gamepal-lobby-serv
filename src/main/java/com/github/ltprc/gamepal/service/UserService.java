package com.github.ltprc.gamepal.service;

import com.github.ltprc.gamepal.dto.UserResponse;
import com.github.ltprc.gamepal.dto.LoginRequest;
import com.github.ltprc.gamepal.dto.LogoffRequest;
import com.github.ltprc.gamepal.dto.RegisterRequest;
import com.github.ltprc.gamepal.dto.CancelAccountRequest;

public interface UserService {
    UserResponse registerAccount(RegisterRequest request);

    UserResponse cancelAccount(CancelAccountRequest request);

    UserResponse login(LoginRequest request);

    UserResponse logoff(LogoffRequest request);

    UserResponse logoff(String blockId, String worldId, String token, boolean needToken);

    UserResponse getWorldNames();

    String getWorldIdByUserCode(String userCode);

    void addUserIntoWorldMap(String userCode, String worldId);
}
