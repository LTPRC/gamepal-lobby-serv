package com.github.ltprc.gamepal.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;

import java.util.concurrent.LinkedBlockingDeque;

import com.github.ltprc.gamepal.dto.UserResponse;
import com.github.ltprc.gamepal.registry.GlobalDataRegistry;
import com.github.ltprc.gamepal.registry.WorldDataRegistry;
import com.github.ltprc.gamepal.service.WorldService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class UserServiceImplLogoffTest {

    private static final String WORLD_ID = "t02-world";
    private static final String USER_CODE = "t02-user";
    private static final String BLOCK_ID = "t02-block";
    private static final String TOKEN = "t02-token";

    private WorldDataRegistry worldDataRegistry;
    private GlobalDataRegistry globalDataRegistry;
    private UserServiceImpl userService;
    private WorldDataRegistry.WorldData worldData;

    @BeforeEach
    void setUp() {
        worldDataRegistry = new WorldDataRegistry();
        globalDataRegistry = new GlobalDataRegistry();
        worldData = worldDataRegistry.getWorldData(WORLD_ID);

        worldData.getUserBlockIdMap().put(USER_CODE, BLOCK_ID);
        worldData.getBlockUserCodeMap().put(BLOCK_ID, USER_CODE);
        worldData.getTokenMap().put(BLOCK_ID, TOKEN);

        WorldService worldService = mock(WorldService.class);
        doAnswer(invocation -> {
            String code = invocation.getArgument(1);
            worldData.getOnlineMap().remove(code);
            return null;
        }).when(worldService).registerOffline(anyString(), anyString());

        userService = new UserServiceImpl();
        ReflectionTestUtils.setField(userService, "worldDataRegistry", worldDataRegistry);
        ReflectionTestUtils.setField(userService, "globalDataRegistry", globalDataRegistry);
        ReflectionTestUtils.setField(userService, "worldService", worldService);
    }

    private void markOnlineWithPendingMessage() {
        worldData.getOnlineMap().put(USER_CODE, System.currentTimeMillis());
        globalDataRegistry.getMessageMap().put(USER_CODE, new LinkedBlockingDeque<>());
    }

    private void assertOfflineStateCleared() {
        assertFalse(worldData.getOnlineMap().containsKey(USER_CODE));
        assertFalse(globalDataRegistry.getMessageMap().containsKey(USER_CODE));
        // Logoff must not remove identity/persistence used by reconnect.
        assertEquals(BLOCK_ID, worldData.getUserBlockIdMap().get(USER_CODE));
        assertEquals(USER_CODE, worldData.getBlockUserCodeMap().get(BLOCK_ID));
        assertEquals(TOKEN, worldData.getTokenMap().get(BLOCK_ID));
    }

    @Test
    void restLogoffWithValidTokenClearsOnlineAndMessages() {
        markOnlineWithPendingMessage();
        UserResponse response = userService.logoff(USER_CODE, WORLD_ID, TOKEN, true);
        assertTrue(response.isSuccess());
        assertOfflineStateCleared();
    }

    @Test
    void wsClosePathPassingBlockIdClearsSameState() {
        markOnlineWithPendingMessage();
        UserResponse response = userService.logoff(BLOCK_ID, WORLD_ID, "", false);
        assertTrue(response.isSuccess());
        assertOfflineStateCleared();
    }

    @Test
    void wrongTokenIsRejectedAndStateIsKept() {
        markOnlineWithPendingMessage();
        UserResponse response = userService.logoff(USER_CODE, WORLD_ID, "wrong", true);
        assertFalse(response.isSuccess());
        assertEquals("1006", response.getCode());
        assertTrue(worldData.getOnlineMap().containsKey(USER_CODE));
        assertTrue(globalDataRegistry.getMessageMap().containsKey(USER_CODE));
    }

    @Test
    void missingTokenIsRejectedWithoutNpe() {
        markOnlineWithPendingMessage();
        UserResponse response = userService.logoff(USER_CODE, WORLD_ID, null, true);
        assertFalse(response.isSuccess());
        assertEquals("1006", response.getCode());
        assertTrue(worldData.getOnlineMap().containsKey(USER_CODE));
    }

    @Test
    void repeatedLogoffIsIdempotent() {
        markOnlineWithPendingMessage();
        assertTrue(userService.logoff(USER_CODE, WORLD_ID, TOKEN, true).isSuccess());
        assertTrue(userService.logoff(USER_CODE, WORLD_ID, TOKEN, true).isSuccess());
        assertOfflineStateCleared();
    }

    @Test
    void unknownIdWithTokenRequiredIsRejected() {
        UserResponse response = userService.logoff("missing-id", WORLD_ID, TOKEN, true);
        assertFalse(response.isSuccess());
        assertEquals("1006", response.getCode());
    }

    @Test
    void nullWorldIdIsRejectedWithoutNpe() {
        UserResponse response = userService.logoff(USER_CODE, null, TOKEN, true);
        assertFalse(response.isSuccess());
        assertEquals("1018", response.getCode());
    }

    @Test
    void unknownIdWithoutTokenIsIdempotentNoOp() {
        UserResponse response = userService.logoff("missing-id", WORLD_ID, "", false);
        assertTrue(response.isSuccess());
    }

    @Test
    void blankIdIsRejectedWithoutThrowing() {
        UserResponse withToken = userService.logoff(null, WORLD_ID, TOKEN, true);
        assertFalse(withToken.isSuccess());
        assertEquals("1006", withToken.getCode());
        assertTrue(userService.logoff(null, WORLD_ID, "", false).isSuccess());
    }
}