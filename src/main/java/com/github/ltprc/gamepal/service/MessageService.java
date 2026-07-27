package com.github.ltprc.gamepal.service;

import javax.servlet.http.HttpServletRequest;

import com.github.ltprc.gamepal.model.message.Message;
import org.springframework.http.ResponseEntity;

public interface MessageService {

    ResponseEntity<String> sendMessage(HttpServletRequest request);

    ResponseEntity<String> collectMessage(String userCode, Message msg);

    void saveMessage(String userCode, Message msg);
}
