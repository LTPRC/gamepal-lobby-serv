$ErrorActionPreference = "Stop"
$base = "D:\workspace-spring-tool-suite-4-4.9.0.RELEASE\gamepal-lobby-serv\src\main\java\com\github\ltprc\gamepal"
$NL = "`n"

function Rep($filePath, $old, $new, $label) {
    $bytes = [System.IO.File]::ReadAllBytes($filePath)
    $c = [System.Text.Encoding]::UTF8.GetString($bytes)
    $c = $c.Replace("`r`n", "`n")
    $oldNorm = $old.Replace("`r`n", "`n")
    $newNorm = $new.Replace("`r`n", "`n")
    if ($c.Contains($oldNorm)) {
        $c = $c.Replace($oldNorm, $newNorm)
        [System.IO.File]::WriteAllBytes($filePath, [System.Text.Encoding]::UTF8.GetBytes($c))
        Write-Host "OK: $label"
    } else {
        Write-Host "SKIP: $label"
    }
}

# ===== 1. MessageService.java =====
$f = "$base\service\MessageService.java"
Rep $f "UserResponse sendMessage(String worldId, SendMessageRequest request);" "UserResponse sendMessage(SendMessageRequest request);" "MS-revert"

# ===== 2. PlayerServiceImpl.java =====
$f = "$base\service\impl\PlayerServiceImpl.java"
Rep $f "public UserResponse updatePlayerInfoCharacter(String blockId, JSONObject req)" "public UserResponse updatePlayerInfoCharacter(String worldId, String blockId, JSONObject req)" "PSI-sig1"
Rep $f "public UserResponse generateNotificationMessage(String blockId, String content)" "public UserResponse generateNotificationMessage(String worldId, String blockId, String content)" "PSI-sig2"
Rep $f "public Map<String, Integer> getRelationMapByBlockId(String blockId)" "public Map<String, Integer> getRelationMapByBlockId(String worldId, String blockId)" "PSI-sig3"
Rep $f "public UserResponse setRelation(String blockId," "public UserResponse setRelation(String worldId, String blockId," "PSI-sig4"
Rep $f "public UserResponse changeVp(String blockId," "public UserResponse changeVp(String worldId, String blockId," "PSI-sig5"
Rep $f "public UserResponse changeHunger(String blockId," "public UserResponse changeHunger(String worldId, String blockId," "PSI-sig6"
Rep $f "public UserResponse changeThirst(String blockId," "public UserResponse changeThirst(String worldId, String blockId," "PSI-sig7"
Rep $f "public UserResponse changePrecision(String blockId," "public UserResponse changePrecision(String worldId, String blockId," "PSI-sig8"
Rep $f "public UserResponse useSkill(String blockId," "public UserResponse useSkill(String worldId, String blockId," "PSI-sig9"
Rep $f "public String findTopBossBlockId(final String blockId)" "public String findTopBossBlockId(String worldId, final String blockId)" "PSI-sig10"
Rep $f "public UserResponse setMember(String blockId," "public UserResponse setMember(String worldId, String blockId," "PSI-sig11"
Rep $f "public UserResponse addDrop(String blockId," "public UserResponse addDrop(String worldId, String blockId," "PSI-sig12"
Rep $f "public UserResponse useDrop(String blockId," "public UserResponse useDrop(String worldId, String blockId," "PSI-sig13"
Rep $f "public UserResponse knockPlayer(String blockId)" "public UserResponse knockPlayer(String worldId, String blockId)" "PSI-sig14"
Rep $f "public UserResponse killPlayer(String blockId)" "public UserResponse killPlayer(String worldId, String blockId)" "PSI-sig15"
Rep $f "public UserResponse pullPlayer(String fromBlockId," "public UserResponse pullPlayer(String worldId, String fromBlockId," "PSI-sig16"
Rep $f "public UserResponse revivePlayer(String blockId)" "public UserResponse revivePlayer(String worldId, String blockId)" "PSI-sig17"
Rep $f "public UserResponse destroyPlayer(String blockId)" "public UserResponse destroyPlayer(String worldId, String blockId)" "PSI-sig18"
Rep $f "public UserResponse updateSkillsByTool(String blockId)" "public UserResponse updateSkillsByTool(String worldId, String blockId)" "PSI-sig19"

# Body: updatePlayerInfoCharacter
Rep $f "UserResponse rst = UserResponse.success();$($NL)        String worldId = userService.getWorldIdByBlockId(blockId);$($NL)        if (null == worldId) {$($NL)            return UserResponse.error(ErrorUtil.ERROR_1016);$($NL)        }$($NL)        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);" "WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);$($NL)        UserResponse rst = UserResponse.success();" "PSI-body1"

# Body: generateNotificationMessage, useSkill, addDrop, useDrop (ERROR_1016 simple)
Rep $f "String worldId = userService.getWorldIdByBlockId(blockId);$($NL)        if (null == worldId) {$($NL)            return UserResponse.error(ErrorUtil.ERROR_1016);$($NL)        }$($NL)        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);" "WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);" "PSI-body2"

# Body: changeVp/Hunger/Thirst/Precision (ERROR_1016 combined)
Rep $f "String worldId = userService.getWorldIdByBlockId(blockId);$($NL)        WorldDataRegistry.WorldData worldData = null == worldId ? null : worldDataRegistry.getWorldData(worldId);$($NL)        if (null == worldId || !worldData.getCreatureMap().containsKey(blockId)$($NL)                || !worldData.getPlayerInfoMap().containsKey(blockId)) {$($NL)            return UserResponse.error(ErrorUtil.ERROR_1016);$($NL)        }" "WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);$($NL)        if (!worldData.getCreatureMap().containsKey(blockId)$($NL)                || !worldData.getPlayerInfoMap().containsKey(blockId)) {$($NL)            return UserResponse.error(ErrorUtil.ERROR_1016);$($NL)        }" "PSI-patF"

# Body: knockPlayer/killPlayer/revivePlayer/destroyPlayer/updateSkillsByTool (ERROR_1007)
Rep $f "String worldId = userService.getWorldIdByBlockId(blockId);$($NL)        WorldDataRegistry.WorldData worldData = null == worldId ? null : worldDataRegistry.getWorldData(worldId);$($NL)        if (null == worldId || !worldData.getCreatureMap().containsKey(blockId)$($NL)                || !worldData.getPlayerInfoMap().containsKey(blockId)) {$($NL)            return UserResponse.error(ErrorUtil.ERROR_1007);$($NL)        }" "WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);$($NL)        if (!worldData.getCreatureMap().containsKey(blockId)$($NL)                || !worldData.getPlayerInfoMap().containsKey(blockId)) {$($NL)            return UserResponse.error(ErrorUtil.ERROR_1007);$($NL)        }" "PSI-patB"

# Body: getRelationMapByBlockId
Rep $f "String worldId = userService.getWorldIdByBlockId(blockId);$($NL)        if (null == worldId) {$($NL)            logger.error(ErrorUtil.ERROR_1016 + `" blockId: `" + blockId);$($NL)            return new ConcurrentHashMap<>();$($NL)        }$($NL)        return relationManager.getRelationMap(worldId, blockId);" "return relationManager.getRelationMap(worldId, blockId);" "PSI-patC"

# Body: setRelation
Rep $f "if (userService.getWorldIdByBlockId(blockId) != userService.getWorldIdByBlockId(nextBlockId)) {$($NL)            return UserResponse.error(ErrorUtil.ERROR_1017);$($NL)        }$($NL)        String worldId = userService.getWorldIdByBlockId(blockId);$($NL)        WorldDataRegistry.WorldData worldData = null == worldId ? null : worldDataRegistry.getWorldData(worldId);$($NL)        if (null == worldId || !worldData.getCreatureMap().containsKey(blockId)" "WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);$($NL)        if (!worldData.getCreatureMap().containsKey(blockId)" "PSI-patD"

# Body: findTopBossBlockId
Rep $f "String worldId = userService.getWorldIdByBlockId(blockId);$($NL)        if (null == worldId) {$($NL)            logger.error(String.valueOf(ErrorUtil.ERROR_1016));$($NL)            return blockId;$($NL)        }$($NL)        return relationManager.findTopBossBlockId(worldId, blockId);" "return relationManager.findTopBossBlockId(worldId, blockId);" "PSI-patE"

# Body: setMember
Rep $f "String worldId = userService.getWorldIdByBlockId(blockId1);$($NL)        WorldDataRegistry.WorldData worldData = null == worldId ? null : worldDataRegistry.getWorldData(worldId);$($NL)        if (null == worldId || !worldData.getCreatureMap().containsKey(blockId)$($NL)                || !worldData.getPlayerInfoMap().containsKey(blockId)) {$($NL)            return UserResponse.error(ErrorUtil.ERROR_1007);$($NL)        }" "WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);$($NL)        if (!worldData.getCreatureMap().containsKey(blockId)$($NL)                || !worldData.getPlayerInfoMap().containsKey(blockId)) {$($NL)            return UserResponse.error(ErrorUtil.ERROR_1007);$($NL)        }" "PSI-pat-setMem"

# Body: pullPlayer
Rep $f "String worldId = userService.getWorldIdByBlockId(toBlockId);$($NL)        WorldDataRegistry.WorldData worldData = null == worldId ? null : worldDataRegistry.getWorldData(worldId);$($NL)        if (null == worldId || !worldData.getCreatureMap().containsKey(toBlockId)$($NL)                || !worldData.getPlayerInfoMap().containsKey(toBlockId)) {$($NL)            return UserResponse.error(ErrorUtil.ERROR_1007);$($NL)        }" "WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);$($NL)        if (!worldData.getCreatureMap().containsKey(toBlockId)$($NL)                || !worldData.getPlayerInfoMap().containsKey(toBlockId)) {$($NL)            return UserResponse.error(ErrorUtil.ERROR_1007);$($NL)        }" "PSI-pat-pull"

# Internal calls
Rep $f "generateNotificationMessage(blockId, " "generateNotificationMessage(worldId, blockId, " "PSI-int-gen"
Rep $f "messageService.collectMessage(blockId, message)" "messageService.collectMessage(worldId, blockId, message)" "PSI-int-coll"

# Boss lookups in toReadableString
Rep $f ".map(bossBlockId -> {$($NL)                    String worldId = userService.getWorldIdByBlockId(bossBlockId);$($NL)                    return worldId == null ? null : worldDataRegistry.getWorldData(worldId).getPlayerInfoMap().get(playerInfo.getBossBlockId());" ".map(bossBlockId -> {$($NL)                    String wId = null;$($NL)                    for (Map.Entry<String, WorldDataRegistry.WorldData> e : worldDataRegistry.getWorlds().entrySet()) {$($NL)                        if (e.getValue().getCreatureMap().containsKey(bossBlockId)) { wId = e.getKey(); break; }$($NL)                    }$($NL)                    return wId == null ? null : worldDataRegistry.getWorldData(wId).getPlayerInfoMap().get(playerInfo.getBossBlockId());" "PSI-boss"
Rep $f ".map(topBossBlockId -> {$($NL)                    String worldId = userService.getWorldIdByBlockId(topBossBlockId);$($NL)                    return worldId == null ? null : worldDataRegistry.getWorldData(worldId).getPlayerInfoMap().get(playerInfo.getTopBossBlockId());" ".map(topBossBlockId -> {$($NL)                    String wId = null;$($NL)                    for (Map.Entry<String, WorldDataRegistry.WorldData> e : worldDataRegistry.getWorlds().entrySet()) {$($NL)                        if (e.getValue().getCreatureMap().containsKey(topBossBlockId)) { wId = e.getKey(); break; }$($NL)                    }$($NL)                    return wId == null ? null : worldDataRegistry.getWorldData(wId).getPlayerInfoMap().get(playerInfo.getTopBossBlockId());" "PSI-topboss"
Write-Host "PSI done"

# ===== 3. MessageServiceImpl.java =====
$f = "$base\service\impl\MessageServiceImpl.java"
Rep $f "import java.math.BigDecimal;" "import java.math.BigDecimal;${NL}import java.util.Map;" "MSI-import"
Rep $f "public UserResponse collectMessage(String blockId, Message msg)" "public UserResponse collectMessage(String worldId, String blockId, Message msg)" "MSI-sig2"
Rep $f "public void saveMessage(String blockId, Message msg)" "public void saveMessage(String worldId, String blockId, Message msg)" "MSI-sig3"

# sendMessage: add worldId resolution
Rep $f "UserResponse rst = UserResponse.success();${NL}        if (msg.getType() == MessageConstants.MESSAGE_TYPE_VOICE) {${NL}            collectMessage(msg.getFromBlockId(), new Message(" "UserResponse rst = UserResponse.success();${NL}        String worldId = null;${NL}        for (Map.Entry<String, WorldDataRegistry.WorldData> entry : worldDataRegistry.getWorlds().entrySet()) {${NL}            if (entry.getValue().getCreatureMap().containsKey(msg.getFromBlockId())) { worldId = entry.getKey(); break; }${NL}        }${NL}        if (null == worldId) { worldId = userService.getWorldIdByUserCode(msg.getFromBlockId()); }${NL}        if (msg.getType() == MessageConstants.MESSAGE_TYPE_VOICE) {${NL}            collectMessage(worldId, msg.getFromBlockId(), new Message(" "MSI-send-body"
Rep $f "collectMessage(msg.getFromBlockId(), msg);" "collectMessage(worldId, msg.getFromBlockId(), msg);" "MSI-send2"

# collectMessage: remove command worldId lookup
Rep $f "String commandContent = StringUtils.trim(msg.getContent().substring(1));${NL}            String worldId = userService.getWorldIdByBlockId(blockId);${NL}            return commandManager.useCommand(worldId, blockId, commandContent);" "String commandContent = StringUtils.trim(msg.getContent().substring(1));${NL}            return commandManager.useCommand(worldId, blockId, commandContent);" "MSI-cmd"

# collectMessage: remove main worldId lookup
Rep $f "String worldId = userService.getWorldIdByBlockId(blockId);${NL}        if (null == worldId) {${NL}            return UserResponse.error(ErrorUtil.ERROR_1016);${NL}        }${NL}        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);" "WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);" "MSI-collect-body"

# Fix saveMessage calls
Rep $f ".forEach(id -> saveMessage(id, msg));" ".forEach(id -> saveMessage(worldId, id, msg));" "MSI-save-foreach"
Rep $f "saveMessage(msg.getToBlockId(), msg);" "saveMessage(worldId, msg.getToBlockId(), msg);" "MSI-save-to"
Rep $f "saveMessage(msg.getFromBlockId(), msg);" "saveMessage(worldId, msg.getFromBlockId(), msg);" "MSI-save-from"

# Fix findTopBossBlockId calls
Rep $f "playerService.findTopBossBlockId(id)" "playerService.findTopBossBlockId(worldId, id)" "MSI-ft1"
Rep $f "playerService.findTopBossBlockId(msg.getFromBlockId())" "playerService.findTopBossBlockId(worldId, msg.getFromBlockId())" "MSI-ft2"

# saveMessage: remove worldId lookup
Rep $f "String worldId = userService.getWorldIdByBlockId(blockId);${NL}        if (null == worldId) {${NL}            logger.error(ErrorUtil.ERROR_1019 + `"blockId: `" + blockId);${NL}            return;${NL}        }${NL}        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);" "WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);" "MSI-save-body"

# npcReactMessage
Rep $f "private void npcReactMessage(String blockId, Message msg)" "private void npcReactMessage(String worldId, String blockId, Message msg)" "MSI-npc-sig"
Rep $f "npcReactMessage(blockId, msg);" "npcReactMessage(worldId, blockId, msg);" "MSI-npc-call"
Rep $f "String worldId = userService.getWorldIdByBlockId(blockId);${NL}        if (null == worldId) {${NL}            logger.error(ErrorUtil.ERROR_1019 + `"blockId: `" + blockId);${NL}            return;${NL}        }${NL}        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);" "WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);" "MSI-npc-body"
Rep $f "playerService.setRelation(blockId, msg.getFromBlockId(), newRelation, true, true);" "playerService.setRelation(worldId, blockId, msg.getFromBlockId(), newRelation, true, true);" "MSI-npc-rel"
Rep $f "collectMessage(msg.getFromBlockId(), returnedMessage);" "collectMessage(worldId, msg.getFromBlockId(), returnedMessage);" "MSI-npc-coll"
Write-Host "MSI done"

# ===== 4. WebSocketServiceImpl.java =====
$f = "$base\service\impl\WebSocketServiceImpl.java"
Rep $f "public void communicate(String blockId, int webStage, JSONObject functions)" "public void communicate(String worldId, String blockId, int webStage, JSONObject functions)" "WSSI-comm-sig"
Rep $f "communicate(blockId, GamePalConstants.WEB_STAGE_START, null);" "communicate(worldId, blockId, GamePalConstants.WEB_STAGE_START, null);" "WSSI-comm-open"
Rep $f "communicate(blockId, webStage, functions);" "communicate(worldId, blockId, webStage, functions);" "WSSI-comm-msg"
Rep $f "String worldId = userService.getWorldIdByBlockId(blockId);${NL}        if (null == worldId) {" "if (null == worldId) {" "WSSI-comm-body"
Rep $f "public void resetPlayerBlockMapByUser(String blockId)" "public void resetPlayerBlockMapByUser(String worldId, String blockId)" "WSSI-reset-sig"
Rep $f "String worldId = userService.getWorldIdByBlockId(blockId);${NL}        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);" "WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);" "WSSI-reset-body"
Rep $f "resetPlayerBlockMapByUser(blockId);" "resetPlayerBlockMapByUser(worldId, blockId);" "WSSI-reset-call"

# Fix resolveUserCode
Rep $f "private String[] resolveUserCode(String userCode) {${NL}        String blockId = userCode;${NL}        String worldId = userService.getWorldIdByBlockId(blockId);${NL}        if (null == worldId) {${NL}            for (Map.Entry<String, WorldDataRegistry.WorldData> entry : worldDataRegistry.getWorlds().entrySet()) {${NL}                String resolved = entry.getValue().getUserCodeToBlockId().get(blockId);${NL}                if (resolved != null) {${NL}                    return new String[]{resolved, entry.getKey()};${NL}                }${NL}            }${NL}            return null;${NL}        }${NL}        return new String[]{blockId, worldId};${NL}    }" "private String[] resolveUserCode(String userCode) {${NL}        for (Map.Entry<String, WorldDataRegistry.WorldData> entry : worldDataRegistry.getWorlds().entrySet()) {${NL}            String resolved = entry.getValue().getUserCodeToBlockId().get(userCode);${NL}            if (resolved != null) {${NL}                return new String[]{resolved, entry.getKey()};${NL}            }${NL}        }${NL}        String worldId = userService.getWorldIdByUserCode(userCode);${NL}        if (null != worldId) {${NL}            return new String[]{userCode, worldId};${NL}        }${NL}        return null;${NL}    }" "WSSI-resolve"

# Fix service calls in onMessage
Rep $f "playerService.updatePlayerInfoCharacter(blockId," "playerService.updatePlayerInfoCharacter(worldId, blockId," "WSSI-update"
Rep $f "messageService.collectMessage(blockId, msg));" "messageService.collectMessage(worldId, blockId, msg));" "WSSI-coll"
Rep $f "playerService.addDrop(blockId," "playerService.addDrop(worldId, blockId," "WSSI-addDrop"
Rep $f "playerService.setRelation(resolvedBlockId1," "playerService.setRelation(worldId, resolvedBlockId1," "WSSI-setRel"
Rep $f "playerService.useSkill(blockId," "playerService.useSkill(worldId, blockId," "WSSI-useSkill"
Rep $f "playerService.setMember(blockId," "playerService.setMember(worldId, blockId," "WSSI-setMem"
Rep $f "playerService.getRelationMapByBlockId(blockId)" "playerService.getRelationMapByBlockId(worldId, blockId)" "WSSI-getRel"
Write-Host "WSSI done"

# ===== 5-10. Manager files =====
$f = "$base\manager\impl\BuffManagerImpl.java"
Rep $f "playerService.generateNotificationMessage(blockId, " "playerService.generateNotificationMessage(worldId, blockId, " "BMI-gen"
Rep $f "playerService.revivePlayer(blockId);" "playerService.revivePlayer(worldId, blockId);" "BMI-revive"
Rep $f "playerService.killPlayer(blockId);" "playerService.killPlayer(worldId, blockId);" "BMI-kill"

$f = "$base\manager\impl\CommandManagerImpl.java"
Rep $f "playerService.generateNotificationMessage(blockId," "playerService.generateNotificationMessage(worldId, blockId," "CMI-gen"
Rep $f "playerService.addDrop(blockId," "playerService.addDrop(worldId, blockId," "CMI-addDrop"
Rep $f "playerService.changeVp(blockId," "playerService.changeVp(worldId, blockId," "CMI-vp"
Rep $f "playerService.revivePlayer(blockId);" "playerService.revivePlayer(worldId, blockId);" "CMI-revive"

$f = "$base\manager\impl\CombatManagerImpl.java"
Rep $f "messageService.collectMessage(blockId, message);" "messageService.collectMessage(worldId, blockId, message);" "CbtMI"

$f = "$base\manager\impl\RelationManagerImpl.java"
Rep $f "messageService.collectMessage(blockId, message);" "messageService.collectMessage(worldId, blockId, message);" "RMI"

$f = "$base\manager\impl\InteractionManagerImpl.java"
Rep $f "playerService.generateNotificationMessage(blockId," "playerService.generateNotificationMessage(worldId, blockId," "IMI-gen"
Rep $f "playerService.pullPlayer(blockId, id);" "playerService.pullPlayer(worldId, blockId, id);" "IMI-pull"

$f = "$base\manager\impl\NpcManagerImpl.java"
Rep $f "playerService.setRelation(blockId," "playerService.setRelation(worldId, blockId," "NPCI-setRel"
Rep $f "playerService.setMember(npcBlockId," "playerService.setMember(worldId, npcBlockId," "NPCI-setMem1"
Rep $f "playerService.setMember(minionBlockId," "playerService.setMember(worldId, minionBlockId," "NPCI-setMem2"
Rep $f "playerService.getRelationMapByBlockId(npcBlockId)" "playerService.getRelationMapByBlockId(worldId, npcBlockId)" "NPCI-getRel"
Rep $f "playerService.useSkill(npcBlockId," "playerService.useSkill(worldId, npcBlockId," "NPCI-useSkill"

$f = "$base\manager\impl\SceneManagerImpl.java"
Rep $f "playerService.destroyPlayer(block.getBlockInfo().getId());" "playerService.destroyPlayer(worldId, block.getBlockInfo().getId());" "SMI-destroy"
Write-Host "Managers done"

# ===== 11-12. WorldServiceImpl + TimedEventTask =====
$f = "$base\service\impl\WorldServiceImpl.java"
Rep $f "userService.logoff(key, `"`", false)" "userService.logoff(key, worldId, `"`", false)" "WSI-logoff"

$f = "$base\task\TimedEventTask.java"
Rep $f "playerService.changeVp(id," "playerService.changeVp(worldId, id," "TET-vp"
Rep $f "playerService.changeHunger(id," "playerService.changeHunger(worldId, id," "TET-hunger"
Rep $f "playerService.changeThirst(id," "playerService.changeThirst(worldId, id," "TET-thirst"
Rep $f "playerService.changePrecision(id," "playerService.changePrecision(worldId, id," "TET-precision"
Rep $f "playerService.getRelationMapByBlockId(id)" "playerService.getRelationMapByBlockId(worldId, id)" "TET-getRel"
Rep $f "playerService.setMember(playerInfo.getBossBlockId()," "playerService.setMember(worldId, playerInfo.getBossBlockId()," "TET-setMem"
Rep $f "userService.logoff(id, `"`", false);" "userService.logoff(id, worldId, `"`", false);" "TET-logoff"
Write-Host "World+Timed done"

Write-Host "`n===== ALL DONE ====="
