package com.github.ltprc.gamepal.model.creature;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InteractionInfo {
    private int type;
    private String id;
    private int code;
    private List<Integer> list;
}
