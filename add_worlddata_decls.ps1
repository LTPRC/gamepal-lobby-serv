$basePath = "D:\workspace-spring-tool-suite-4-4.9.0.RELEASE\gamepal-lobby-serv\src\main\java\com\github\ltprc\gamepal"
$utf8NoBom = New-Object System.Text.UTF8Encoding $false

# For each file, define method patterns and where to insert worldData declaration
# Pattern: after "public/private ... methodSig(GameWorld world" + optional params + ") {" + newline
# Insert: "        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());"

$decl = '        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());'

# FarmManagerImpl: methods updateFarmStatus, plant, gather, generateCropByFarm
$f = Join-Path $basePath "manager\impl\FarmManagerImpl.java"
$c = [System.IO.File]::ReadAllText($f, $utf8NoBom)
$c = $c -replace '(public void updateFarmStatus\(GameWorld world\) \{\r?\n)', "`$1$decl`n"
$c = $c -replace '(public void plant\(GameWorld world, String userCode, String farmId, String cropCode\) \{\r?\n)', "`$1$decl`n"
$c = $c -replace '(public void gather\(GameWorld world, String userCode, String farmId\) \{\r?\n)', "`$1$decl`n"
$c = $c -replace '(public Optional<Block> generateCropByFarm\(GameWorld world, Block farmBlock\) \{\r?\n)', "`$1$decl`n"
[System.IO.File]::WriteAllText($f, $c, $utf8NoBom)
Write-Host "Fixed FarmManagerImpl"

# ItemManagerImpl: methods useItem, getItem, getPreservedItem, getInteractedItem, recycleItem, useRecipe, useTools, useOutfits, useConsumable, peekRandomJunk
$f = Join-Path $basePath "manager\impl\ItemManagerImpl.java"
$c = [System.IO.File]::ReadAllText($f, $utf8NoBom)
$c = $c -replace '(public boolean useItem\(GameWorld world, String userCode, String itemNo, int itemAmount\) \{\r?\n)', "`$1$decl`n"
$c = $c -replace '(public boolean getItem\(GameWorld world, String userCode, String itemNo, int itemAmount, boolean isNotified\) \{\r?\n)', "`$1$decl`n"
$c = $c -replace '(public boolean getPreservedItem\(GameWorld world, String userCode, String itemNo, int itemAmount\) \{\r?\n)', "`$1$decl`n"
$c = $c -replace '(public void getInteractedItem\(GameWorld world, String userCode, String itemNo, int itemAmount\) \{\r?\n)', "`$1$decl`n"
$c = $c -replace '(public void recycleItem\(GameWorld world, String userCode, String itemNo, int itemAmount\) \{\r?\n)', "`$1$decl`n"
$c = $c -replace '(public void useRecipe\(GameWorld world, String userCode, String recipeNo, int recipeAmount\) \{\r?\n)', "`$1$decl`n"
$c = $c -replace '(public boolean useTools\(GameWorld world, String userCode, String itemNo\) \{\r?\n)', "`$1$decl`n"
$c = $c -replace '(public boolean useOutfits\(GameWorld world, String userCode, String itemNo\) \{\r?\n)', "`$1$decl`n"
$c = $c -replace '(public boolean useConsumable\(GameWorld world, String userCode, String itemNo, int itemAmount\) \{\r?\n)', "`$1$decl`n"
$c = $c -replace '(public Optional<Junk> peekRandomJunk\(GameWorld world, String userCode\) \{\r?\n)', "`$1$decl`n"
[System.IO.File]::WriteAllText($f, $c, $utf8NoBom)
Write-Host "Fixed ItemManagerImpl"

# SkillManagerImpl: method executeSkill
$f = Join-Path $basePath "manager\impl\SkillManagerImpl.java"
$c = [System.IO.File]::ReadAllText($f, $utf8NoBom)
$c = $c -replace '(public boolean executeSkill\(GameWorld world, String userCode, int skillNo\) \{\r?\n)', "`$1$decl`n"
[System.IO.File]::WriteAllText($f, $c, $utf8NoBom)
Write-Host "Fixed SkillManagerImpl"

# WebSocketServiceImpl: methods onMessage, communicate, resetPlayerBlockMapByUser, resetPlayerBlockMapByBlock, resetPlayerBlockMapByUserAndBlock
$f = Join-Path $basePath "service\impl\WebSocketServiceImpl.java"
$c = [System.IO.File]::ReadAllText($f, $utf8NoBom)
# onMessage: insert after "Block player = worldData.getCreatureMap" -> need to insert BEFORE it
$c = $c -replace '(\s+)(Block player = worldData\.getCreatureMap\(\))', "`$1$decl`$1`$2"
# communicate: insert after the null check for world, before "String token"
$c = $c -replace '(\s+)(// Return stored token)', "`$1$decl`$1`$2"
# resetPlayerBlockMapByUser
$c = $c -replace '(GameWorld world = userService\.getWorldByUserCode\(userCode\);\r?\n)(\s+)(worldData\.getPlayerBlockMap)', "`$1`$2$decl`$2`$3"
# resetPlayerBlockMapByBlock
$c = $c -replace '(public void resetPlayerBlockMapByBlock\(GameWorld world, String id\) \{\r?\n)', "`$1$decl`n"
# resetPlayerBlockMapByUserAndBlock
$c = $c -replace '(public void resetPlayerBlockMapByUserAndBlock\(GameWorld world, String userCode, String id\) \{\r?\n)', "`$1$decl`n"
[System.IO.File]::WriteAllText($f, $c, $utf8NoBom)
Write-Host "Fixed WebSocketServiceImpl"

Write-Host "All done!"
