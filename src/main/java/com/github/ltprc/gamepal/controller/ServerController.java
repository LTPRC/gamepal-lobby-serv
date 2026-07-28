package com.github.ltprc.gamepal.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.github.ltprc.gamepal.dto.CancelAccountRequest;
import com.github.ltprc.gamepal.dto.UserResponse;
import com.github.ltprc.gamepal.dto.LoginRequest;
import com.github.ltprc.gamepal.dto.LogoffRequest;
import com.github.ltprc.gamepal.dto.RegisterRequest;
import com.github.ltprc.gamepal.dto.SendMessageRequest;
import com.github.ltprc.gamepal.service.MessageService;
import com.github.ltprc.gamepal.service.UserService;
import com.github.ltprc.gamepal.util.ErrorUtil;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class ServerController {

    @Autowired
    private UserService userService;

    @Autowired
    private MessageService messageService;

    @RequestMapping(value = "/register", method = RequestMethod.POST)
    public ResponseEntity<String> registerAccount(@RequestBody JSONObject requestBody) {
        try {
            RegisterRequest request = requestBody.getJSONObject("body").toJavaObject(RegisterRequest.class);
            UserResponse response = userService.registerAccount(request);
            return toResponseEntity(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1002));
        }
    }

    @RequestMapping(value = "/cancel", method = RequestMethod.POST)
    public ResponseEntity<String> cancelAccount(@RequestBody JSONObject requestBody) {
        try {
            CancelAccountRequest request = requestBody.getJSONObject("body").toJavaObject(CancelAccountRequest.class);
            UserResponse response = userService.cancelAccount(request);
            return toResponseEntity(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1002));
        }
    }

    @RequestMapping(value = "/login", method = RequestMethod.POST)
    public ResponseEntity<String> login(@RequestBody JSONObject requestBody) {
        try {
            LoginRequest request = requestBody.getJSONObject("body").toJavaObject(LoginRequest.class);
            UserResponse response = userService.login(request);
            return toResponseEntity(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1002));
        }
    }

    @RequestMapping(value = "/logoff", method = RequestMethod.POST)
    public ResponseEntity<String> logoff(@RequestBody JSONObject requestBody) {
        try {
            LogoffRequest request = requestBody.getJSONObject("body").toJavaObject(LogoffRequest.class);
            UserResponse response = userService.logoff(request);
            return toResponseEntity(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1002));
        }
    }

    /**
     * Still in use
     */
    @RequestMapping(value = "/sendmsg", method = RequestMethod.POST)
    public ResponseEntity<String> sendMessage(@RequestBody JSONObject requestBody) {
        try {
            SendMessageRequest request = requestBody.getJSONObject("body").toJavaObject(SendMessageRequest.class);
            UserResponse response = messageService.sendMessage(request);
            return toResponseEntity(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(JSON.toJSONString(ErrorUtil.ERROR_1002));
        }
    }

    @RequestMapping(value = "/getworldnames", method = RequestMethod.POST)
    public ResponseEntity<String> getWorldNames() {
        UserResponse response = userService.getWorldNames();
        return toResponseEntity(response);
    }

    private ResponseEntity<String> toResponseEntity(UserResponse response) {
        JSONObject json = new JSONObject();
        json.put("code", response.getCode());
        if (response.getData() != null) {
            json.putAll(response.getData());
        }
        if (response.getBody() != null) {
            json.putAll(response.getBody());
        }
        String body = json.toJSONString();
        if (response.isSuccess()) {
            return ResponseEntity.ok().body(body);
        }
        return ResponseEntity.badRequest().body(body);
    }
}
