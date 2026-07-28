package com.github.ltprc.gamepal.dto;

import lombok.Data;

@Data
public class LoginRequest {
    private String username;
    private String password;
    private String worldId;
}
