$ErrorActionPreference = "Stop"
$f = "D:\workspace-spring-tool-suite-4-4.9.0.RELEASE\gamepal-lobby-serv\src\main\java\com\github\ltprc\gamepal\service\impl\WebSocketServiceImpl.java"
$bytes = [System.IO.File]::ReadAllBytes($f)
$c = [System.Text.Encoding]::UTF8.GetString($bytes)
$c = $c.Replace("`r`n", "`n")

$NL = "`n"

$old = "    private String[] resolveUserCode(String userCode) {" + $NL
$old += "        String blockId = userCode;" + $NL
$old += "        if (null == worldId) {" + $NL
$old += "            for (Map.Entry<String, WorldDataRegistry.WorldData> entry : worldDataRegistry.getWorlds().entrySet()) {" + $NL
$old += "                String resolved = entry.getValue().getUserCodeToBlockId().get(blockId);" + $NL
$old += "                if (resolved != null) {" + $NL
$old += "                    return new String[]{resolved, entry.getKey()};" + $NL
$old += "                }" + $NL
$old += "            }" + $NL
$old += "            return null;" + $NL
$old += "        }" + $NL
$old += "        return new String[]{blockId, worldId};" + $NL
$old += "    }"

$new = "    private String[] resolveUserCode(String userCode) {" + $NL
$new += "        for (Map.Entry<String, WorldDataRegistry.WorldData> entry : worldDataRegistry.getWorlds().entrySet()) {" + $NL
$new += "            String resolved = entry.getValue().getUserCodeToBlockId().get(userCode);" + $NL
$new += "            if (resolved != null) {" + $NL
$new += "                return new String[]{resolved, entry.getKey()};" + $NL
$new += "            }" + $NL
$new += "        }" + $NL
$new += "        String worldId = userService.getWorldIdByUserCode(userCode);" + $NL
$new += "        if (null != worldId) {" + $NL
$new += "            return new String[]{userCode, worldId};" + $NL
$new += "        }" + $NL
$new += "        return null;" + $NL
$new += "    }"

if ($c.Contains($old)) {
    $c = $c.Replace($old, $new)
    [System.IO.File]::WriteAllBytes($f, [System.Text.Encoding]::UTF8.GetBytes($c))
    Write-Host "Fixed resolveUserCode!"
} else {
    Write-Host "Pattern not found"
}
