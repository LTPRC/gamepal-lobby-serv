package com.github.ltprc.gamepal.dto;

import lombok.Data;

@Data
public class LogoffRequest {
    private String userCode;
    private String token;
}
