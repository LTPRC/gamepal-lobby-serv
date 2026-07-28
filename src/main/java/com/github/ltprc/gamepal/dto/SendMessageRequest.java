package com.github.ltprc.gamepal.dto;

import lombok.Data;

@Data
public class SendMessageRequest {
    private Integer type;
    private Integer scope;
    private String fromUserCode;
    private String toUserCode;
    private String content;
}
