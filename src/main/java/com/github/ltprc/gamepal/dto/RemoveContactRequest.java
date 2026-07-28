package com.github.ltprc.gamepal.dto;

import lombok.Data;

@Data
public class RemoveContactRequest {
    private String userCode;
    private String nextUserCode;
}
