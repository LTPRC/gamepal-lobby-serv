package com.github.ltprc.gamepal.dto;

import com.alibaba.fastjson.JSONObject;
import com.github.ltprc.gamepal.util.ErrorUtil;
import com.github.ltprc.gamepal.util.GamepalError;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
public class UserResponse {

    private String code;
    private Map<String, Object> data;
    private JSONObject body;

    public UserResponse() {
        this.data = new HashMap<>();
        this.body = new JSONObject();
    }

    public static UserResponse success() {
        UserResponse response = new UserResponse();
        response.setCode(ErrorUtil.CODE_SUCCESS);
        return response;
    }

    public static UserResponse error(GamepalError error) {
        UserResponse response = new UserResponse();
        response.setCode(error.getCode());
        response.getData().put("msg", error.getMsg());
        return response;
    }

    public UserResponse put(String key, Object value) {
        this.data.put(key, value);
        return this;
    }

    public boolean isSuccess() {
        return ErrorUtil.CODE_SUCCESS.equals(this.code);
    }
}
