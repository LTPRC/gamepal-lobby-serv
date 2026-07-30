package com.github.ltprc.gamepal.service;


import javax.websocket.Session;

public interface WebSocketService {

    void onMessage(String message);

    void onOpen(Session session, String userCode);

    void onClose(String userCode);

    void resetCachedBlockMapByUser(String worldId, String blockId);

    void resetCachedBlockMapByBlock(String worldId, String id);

    void resetCachedBlockMapByUserAndBlock(String worldId, String userCode, String id);
}
