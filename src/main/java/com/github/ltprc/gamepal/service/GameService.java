package com.github.ltprc.gamepal.service;


public interface GameService {

    int addGame(String worldId, int gameType);

    boolean joinGame(String worldId, int number, String userCode);

    boolean leaveGame(String worldId, int number, String userCode);

    boolean prepareGame(String worldId, int number, String userCode);

    boolean startGame(String worldId, int number);

    boolean terminateGame(String worldId, int number);
}
