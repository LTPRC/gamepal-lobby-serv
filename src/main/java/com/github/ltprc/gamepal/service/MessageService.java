package com.github.ltprc.gamepal.service;

import com.github.ltprc.gamepal.dto.GameResponse;
import com.github.ltprc.gamepal.dto.SendMessageRequest;
import com.github.ltprc.gamepal.model.message.Message;

public interface MessageService {

    GameResponse sendMessage(SendMessageRequest request);

    GameResponse collectMessage(String userCode, Message msg);

    void saveMessage(String userCode, Message msg);
}
