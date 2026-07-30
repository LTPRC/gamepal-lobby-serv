$ErrorActionPreference = "Stop"
$base = "D:\workspace-spring-tool-suite-4-4.9.0.RELEASE\gamepal-lobby-serv\src\main\java\com\github\ltprc\gamepal"

function Get-LineEnding($filePath) {
    $bytes = [System.IO.File]::ReadAllBytes($filePath)
    for ($i = 0; $i -lt $bytes.Length; $i++) {
        if ($bytes[$i] -eq 10) {
            if ($i -gt 0 -and $bytes[$i-1] -eq 13) { return "`r`n" }
            else { return "`n" }
        }
    }
    return "`r`n"
}

function DoReplace($filePath, $old, $new, $label) {
    $content = [System.IO.File]::ReadAllText($filePath, [System.Text.Encoding]::UTF8)
    if ($content.Contains($old)) {
        $content = $content.Replace($old, $new)
        [System.IO.File]::WriteAllText($filePath, $content, (New-Object System.Text.UTF8Encoding $false))
        Write-Host "OK: $label"
    } else {
        Write-Host "SKIP: $label"
    }
}

$nl = Get-LineEnding "$base\service\impl\UserServiceImpl.java"
Write-Host "Line ending: $(if($nl -eq "`r`n"){'CRLF'}else{'LF'})"

# ===== 1. UserService.java =====
$f = "$base\service\UserService.java"
DoReplace $f "UserResponse logoff(String blockId, String token, boolean needToken);" "UserResponse logoff(String blockId, String worldId, String token, boolean needToken);" "UserService-logoff"

# ===== 2. UserServiceImpl.java =====
$f = "$base\service\impl\UserServiceImpl.java"

# 2a. Fix logoff(LogoffRequest) - add worldId resolution
$old1 = "        String blockId = userCode; // fallback" + $nl +
    "        for (Map.Entry<String, WorldDataRegistry.WorldData> entry : worldDataRegistry.getWorlds().entrySet()) {" + $nl +
    "            String resolved = entry.getValue().getUserCodeToBlockId().get(userCode);" + $nl +
    "            if (resolved != null) {" + $nl +
    "                blockId = resolved;" + $nl +
    "                break;" + $nl +
    "            }" + $nl +
    "        }" + $nl +
    "        return logoff(blockId, token, true);"
$new1 = "        String blockId = userCode; // fallback" + $nl +
    "        String worldId = null;" + $nl +
    "        for (Map.Entry<String, WorldDataRegistry.WorldData> entry : worldDataRegistry.getWorlds().entrySet()) {" + $nl +
    "            String resolved = entry.getValue().getUserCodeToBlockId().get(userCode);" + $nl +
    "            if (resolved != null) {" + $nl +
    "                blockId = resolved;" + $nl +
    "                worldId = entry.getKey();" + $nl +
    "                break;" + $nl +
    "            }" + $nl +
    "        }" + $nl +
    "        return logoff(blockId, worldId, token, true);"
DoReplace $f $old1 $new1 "US-logoffReq"

# 2b. Fix logoff method signature
$old2 = "    public UserResponse logoff(String blockId, String token, boolean needToken) {" + $nl +
    "        UserResponse rst = UserResponse.success();" + $nl +
    "        String worldId = getWorldIdByBlockId(blockId);" + $nl
$new2 = "    public UserResponse logoff(String blockId, String worldId, String token, boolean needToken) {" + $nl +
    "        UserResponse rst = UserResponse.success();" + $nl
DoReplace $f $old2 $new2 "US-logoff"

# 2c. Fix addUserIntoWorldMap param
$old3 = "public void addUserIntoWorldMap(String blockId, String worldId) {" + $nl + "        userWorldMap.put(blockId, worldId);"
$new3 = "public void addUserIntoWorldMap(String userCode, String worldId) {" + $nl + "        userWorldMap.put(userCode, worldId);"
DoReplace $f $old3 $new3 "US-addUser"

# 2d. All simple single-line replacements
$c = [System.IO.File]::ReadAllText($f, [System.Text.Encoding]::UTF8)
$c = $c.Replace("// blockId, worldId", "// userCode, worldId")
$c = $c.Replace("public String getWorldIdByBlockId(String blockId) {", "public String getWorldIdByUserCode(String userCode) {")
$c = $c.Replace("String worldId = userWorldMap.get(blockId);", "String worldId = userWorldMap.get(userCode);")
$c = $c.Replace('logger.error(ErrorUtil.ERROR_1016 + "blockId: " + blockId);', 'logger.error(ErrorUtil.ERROR_1016 + "userCode: " + userCode);')
$old4 = '        worldData.getTokenMap().put(blockId, token);' + $nl + '        rst.put("userCode", userCode);'
$new4 = '        worldData.getTokenMap().put(blockId, token);' + $nl + '        addUserIntoWorldMap(userCode, worldId);' + $nl + '        rst.put("userCode", userCode);'
$c = $c.Replace($old4, $new4)
[System.IO.File]::WriteAllText($f, $c, (New-Object System.Text.UTF8Encoding $false))
Write-Host "OK: US-simple"

# ===== 3. PlayerService.java =====
$f = "$base\service\PlayerService.java"
$c = [System.IO.File]::ReadAllText($f, [System.Text.Encoding]::UTF8)
$methods = @(
    @("updatePlayerInfoCharacter(String blockId", "updatePlayerInfoCharacter(String worldId, String blockId"),
    @("generateNotificationMessage(String blockId", "generateNotificationMessage(String worldId, String blockId"),
    @("setRelation(String blockId", "setRelation(String worldId, String blockId"),
    @("getRelationMapByBlockId(String blockId)", "getRelationMapByBlockId(String worldId, String blockId)"),
    @("changeVp(String blockId", "changeVp(String worldId, String blockId"),
    @("changeHunger(String blockId", "changeHunger(String worldId, String blockId"),
    @("changeThirst(String blockId", "changeThirst(String worldId, String blockId"),
    @("changePrecision(String blockId", "changePrecision(String worldId, String blockId"),
    @("useSkill(String blockId", "useSkill(String worldId, String blockId"),
    @("setMember(String blockId", "setMember(String worldId, String blockId"),
    @("findTopBossBlockId(final String blockId)", "findTopBossBlockId(String worldId, final String blockId)"),
    @("addDrop(String blockId", "addDrop(String worldId, String blockId"),
    @("useDrop(String blockId", "useDrop(String worldId, String blockId"),
    @("knockPlayer(String blockId)", "knockPlayer(String worldId, String blockId)"),
    @("killPlayer(String blockId)", "killPlayer(String worldId, String blockId)"),
    @("pullPlayer(String fromBlockId", "pullPlayer(String worldId, String fromBlockId"),
    @("revivePlayer(String blockId)", "revivePlayer(String worldId, String blockId)"),
    @("destroyPlayer(String blockId)", "destroyPlayer(String worldId, String blockId)"),
    @("updateSkillsByTool(String blockId)", "updateSkillsByTool(String worldId, String blockId)")
)
foreach ($m in $methods) { $c = $c.Replace($m[0], $m[1]) }
[System.IO.File]::WriteAllText($f, $c, (New-Object System.Text.UTF8Encoding $false))
Write-Host "OK: PlayerService.java"

# ===== 4. MessageService.java =====
$f = "$base\service\MessageService.java"
$c = [System.IO.File]::ReadAllText($f, [System.Text.Encoding]::UTF8)
$c = $c.Replace("sendMessage(SendMessageRequest request)", "sendMessage(String worldId, SendMessageRequest request)")
$c = $c.Replace("collectMessage(String blockId, Message msg)", "collectMessage(String worldId, String blockId, Message msg)")
$c = $c.Replace("saveMessage(String blockId, Message msg)", "saveMessage(String worldId, String blockId, Message msg)")
[System.IO.File]::WriteAllText($f, $c, (New-Object System.Text.UTF8Encoding $false))
Write-Host "OK: MessageService.java"

Write-Host "`nPart 1 done!"
