$ErrorActionPreference = "Stop"
$base = "D:\workspace-spring-tool-suite-4-4.9.0.RELEASE\gamepal-lobby-serv\src\main\java\com\github\ltprc\gamepal"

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

# 1. WebSocketService interface - param name is userCode not blockId
$f = "$base\service\WebSocketService.java"
Rep $f "void resetPlayerBlockMapByUser(String userCode);" "void resetPlayerBlockMapByUser(String worldId, String blockId);" "WS-reset-sig"

# 2. EventManagerImpl - uses targetBlockId and blockBlockId
$f = "$base\manager\impl\EventManagerImpl.java"
Rep $f "playerService.changeVp(targetBlockId," "playerService.changeVp(worldId, targetBlockId," "EMI-changeVp"
Rep $f "playerService.knockPlayer(blockBlockId)" "playerService.knockPlayer(worldId, blockBlockId)" "EMI-knock"

# 3. MovementManagerImpl - uses worldMovingBlock and block1Id
$f = "$base\manager\impl\MovementManagerImpl.java"
Rep $f "playerService.generateNotificationMessage(worldMovingBlock.getBlockInfo().getId()," "playerService.generateNotificationMessage(worldId, worldMovingBlock.getBlockInfo().getId()," "MMI-gen"
Rep $f "playerService.useDrop(block1Id," "playerService.useDrop(worldId, block1Id," "MMI-useDrop"

Write-Host "Fix2 done"
