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

# ===== 1. PlayerServiceImpl.java - fix playerInfoMap references =====
$f = "$base\service\impl\PlayerServiceImpl.java"
Rep $f "playerInfoMap.get(blockId2)" "worldData.getPlayerInfoMap().get(blockId2)" "PSI-piMap1"
Rep $f "playerInfoMap.get(blockId1)" "worldData.getPlayerInfoMap().get(blockId1)" "PSI-piMap2"

# ===== 2. WebSocketService.java - fix interface =====
$f = "$base\service\WebSocketService.java"
# Check current signature
Rep $f "void resetPlayerBlockMapByUser(String blockId);" "void resetPlayerBlockMapByUser(String worldId, String blockId);" "WS-reset-sig"

# ===== 3. WebSocketServiceImpl.java - fix resetPlayerBlockMapByUser =====
$f = "$base\service\impl\WebSocketServiceImpl.java"
Rep $f "public void resetPlayerBlockMapByUser(String blockId) {" "public void resetPlayerBlockMapByUser(String worldId, String blockId) {" "WSSI-reset-sig2"
Rep $f "String worldId = userService.getWorldIdByUserCode(blockId);${NL}        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);" "WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);" "WSSI-reset-body2"
# Fix callers of resetPlayerBlockMapByUser - onOpen/onClose pass worldId already
Rep $f "resetPlayerBlockMapByUser(blockId);" "resetPlayerBlockMapByUser(worldId, blockId);" "WSSI-reset-call2"

# ===== 4. EventManagerImpl.java =====
$f = "$base\manager\impl\EventManagerImpl.java"
# changeVp(blockId, ...) -> changeVp(worldId, blockId, ...)
# Need to find context around lines 202, 222
# These methods should have worldId available as param
Rep $f "playerService.changeVp(blockId," "playerService.changeVp(worldId, blockId," "EMI-changeVp"
# knockPlayer(blockId) -> knockPlayer(worldId, blockId)
Rep $f "playerService.knockPlayer(blockId)" "playerService.knockPlayer(worldId, blockId)" "EMI-knock"

# ===== 5. FarmManagerImpl.java =====
$f = "$base\manager\impl\FarmManagerImpl.java"
Rep $f "playerService.generateNotificationMessage(blockId," "playerService.generateNotificationMessage(worldId, blockId," "FMI-gen"

# ===== 6. ItemManagerImpl.java =====
$f = "$base\manager\impl\ItemManagerImpl.java"
# updateSkillsByTool(blockId) -> updateSkillsByTool(worldId, blockId)
Rep $f "playerService.updateSkillsByTool(blockId)" "playerService.updateSkillsByTool(worldId, blockId)" "IMI-updateSkills"
# generateNotificationMessage(blockId, ...) -> generateNotificationMessage(worldId, blockId, ...)
Rep $f "playerService.generateNotificationMessage(blockId," "playerService.generateNotificationMessage(worldId, blockId," "IMI-gen"
# changeVp(blockId, ...) -> changeVp(worldId, blockId, ...)
Rep $f "playerService.changeVp(blockId," "playerService.changeVp(worldId, blockId," "IMI-changeVp"
# changeHunger(blockId, ...) -> changeHunger(worldId, blockId, ...)
Rep $f "playerService.changeHunger(blockId," "playerService.changeHunger(worldId, blockId," "IMI-changeHunger"
# changeThirst(blockId, ...) -> changeThirst(worldId, blockId, ...)
Rep $f "playerService.changeThirst(blockId," "playerService.changeThirst(worldId, blockId," "IMI-changeThirst"
# revivePlayer(blockId) -> revivePlayer(worldId, blockId)
Rep $f "playerService.revivePlayer(blockId)" "playerService.revivePlayer(worldId, blockId)" "IMI-revive"

# ===== 7. MovementManagerImpl.java =====
$f = "$base\manager\impl\MovementManagerImpl.java"
Rep $f "playerService.generateNotificationMessage(blockId," "playerService.generateNotificationMessage(worldId, blockId," "MMI-gen"
Rep $f "playerService.useDrop(blockId," "playerService.useDrop(worldId, blockId," "MMI-useDrop"

Write-Host "All fixes done"
