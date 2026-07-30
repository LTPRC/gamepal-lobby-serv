package com.github.ltprc.gamepal.dto;

import lombok.Data;

@Data
public class SendMessageRequest {
    private Integer type;
    private Integer scope;
    private String fromBlockId;
    private String toBlockId;
    private String content;
}
