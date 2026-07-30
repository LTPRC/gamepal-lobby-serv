$f = "src\main\java\com\github\ltprc\gamepal\service\impl\WebSocketServiceImpl.java"
$content = [System.IO.File]::ReadAllText($f, [System.Text.Encoding]::UTF8)

$old = @"
        // BlockId information
        String realUserCode = resolveBlockIdToUserCode(blockId, worldData);
        rst.put("userCode", realUserCode);
        String worldId = userService.getWorldIdByBlockId(blockId);
        if (null == worldId) {
            logger.warn(ErrorUtil.ERROR_1016 + "blockId: " + blockId);
            rst.put("error", ErrorUtil.ERROR_1016);
            transmit(rst, blockId, null);
            return;
        }

        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
"@

$new = @"
        // BlockId information
        String worldId = userService.getWorldIdByBlockId(blockId);
        if (null == worldId) {
            logger.warn(ErrorUtil.ERROR_1016 + "blockId: " + blockId);
            rst.put("userCode", blockId);
            rst.put("error", ErrorUtil.ERROR_1016);
            transmit(rst, blockId, null);
            return;
        }

        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(worldId);
        String realUserCode = resolveBlockIdToUserCode(blockId, worldData);
        rst.put("userCode", realUserCode);
"@

if ($content.Contains($old)) {
    $content = $content.Replace($old, $new)
    [System.IO.File]::WriteAllText($f, $content, [System.Text.Encoding]::UTF8)
    Write-Host "Fixed!"
} else {
    Write-Host "Pattern not found"
}
