package com.github.ltprc.gamepal.dto;

import com.github.ltprc.gamepal.util.ErrorUtil;
import com.github.ltprc.gamepal.util.GamepalError;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
public class GameResponse {

    private String code;
    private Map<String, Object> data;

    public GameResponse() {
        this.data = new HashMap<>();
    }

    public static GameResponse success() {
        GameResponse response = new GameResponse();
        response.setCode(ErrorUtil.CODE_SUCCESS);
        return response;
    }

    public static GameResponse error(GamepalError error) {
        GameResponse response = new GameResponse();
        response.setCode(error.getCode());
        response.getData().put("msg", error.getMsg());
        return response;
    }

    public GameResponse put(String key, Object value) {
        this.data.put(key, value);
        return this;
    }

    public boolean isSuccess() {
        return ErrorUtil.CODE_SUCCESS.equals(this.code);
    }
}
