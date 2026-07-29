$basePath = "D:\workspace-spring-tool-suite-4-4.9.0.RELEASE\gamepal-lobby-serv\src\main\java\com\github\ltprc\gamepal"

$mapMethods = @(
    'getRegionMap', 'getGameMap', 'getTerminalMap', 'getPlayerInfoMap', 'getFlagMap',
    'getNpcBrainMap', 'getOnlineMap', 'getMessageMap', 'getPlayerBlockMap',
    'getInteractionInfoMap', 'getRelationMap', 'getControlInfoMap', 'getBlockMap',
    'getSourceMap', 'getCreatureMap', 'getBagInfoMap', 'getPreservedBagInfoMap',
    'getDropMap', 'getTeleportMap', 'getFarmMap', 'getTextDisplayMap'
)

$files = Get-ChildItem -Recurse -Filter "*.java" -Path "$basePath\manager\impl","$basePath\service\impl","$basePath\task" | Where-Object { $_.Name -ne "GameWorld.java" }

foreach ($file in $files) {
    $content = Get-Content $file.FullName -Raw
    $original = $content
    
    # Replace world.getXxxMap() -> worldData.getXxxMap()
    foreach ($method in $mapMethods) {
        $content = $content -replace "world\.$method\(\)", "worldData.$method()"
    }
    
    # Replace world.getWorldDataRegistry() -> worldDataRegistry
    $content = $content -replace 'world\.getWorldDataRegistry\(\)', 'worldDataRegistry'
    
    if ($content -ne $original) {
        Set-Content -Path $file.FullName -Value $content -NoNewline
        Write-Host "Updated: $($file.Name)"
    }
}
