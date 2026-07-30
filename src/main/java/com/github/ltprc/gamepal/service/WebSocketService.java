package com.github.ltprc.gamepal.service;


import javax.websocket.Session;

public interface WebSocketService {

    void onMessage(String message);

    void onOpen(Session session, String userCode);

    void onClose(String userCode);

    void resetPlayerBlockMapByUser(String worldId, String blockId);

    void resetPlayerBlockMapByBlock(String worldId, String id);

    void resetPlayerBlockMapByUserAndBlock(String worldId, String userCode, String id);
}
