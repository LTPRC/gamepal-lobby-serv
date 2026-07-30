package com.github.ltprc.gamepal.service;

import com.github.ltprc.gamepal.dto.UserResponse;
import com.github.ltprc.gamepal.dto.SendMessageRequest;
import com.github.ltprc.gamepal.model.message.Message;

public interface MessageService {

    UserResponse sendMessage(SendMessageRequest request);

    UserResponse collectMessage(String worldId, String blockId, Message msg);

    void saveMessage(String worldId, String blockId, Message msg);
}
