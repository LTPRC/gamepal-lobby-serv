package com.github.ltprc.gamepal.dto;

import lombok.Data;

@Data
public class SendMessageRequest {
    private String userCode;
    private Integer type;
    private String content;
}
