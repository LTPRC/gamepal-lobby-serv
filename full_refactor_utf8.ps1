$basePath = "D:\workspace-spring-tool-suite-4-4.9.0.RELEASE\gamepal-lobby-serv\src\main\java\com\github\ltprc\gamepal"
$importLine = "import com.github.ltprc.gamepal.registry.WorldDataRegistry;"
$utf8NoBom = New-Object System.Text.UTF8Encoding $false

$mapMethods = @(
    'getRegionMap', 'getGameMap', 'getTerminalMap', 'getPlayerInfoMap', 'getFlagMap',
    'getNpcBrainMap', 'getOnlineMap', 'getMessageMap', 'getPlayerBlockMap',
    'getInteractionInfoMap', 'getRelationMap', 'getControlInfoMap', 'getBlockMap',
    'getSourceMap', 'getCreatureMap', 'getBagInfoMap', 'getPreservedBagInfoMap',
    'getDropMap', 'getTeleportMap', 'getFarmMap', 'getTextDisplayMap'
)

$files = Get-ChildItem -Recurse -Filter "*.java" -Path "$basePath\manager\impl","$basePath\service\impl","$basePath\task"

foreach ($file in $files) {
    $content = [System.IO.File]::ReadAllText($file.FullName)
    $original = $content
    
    # 1. Replace world.getXxxMap() -> worldData.getXxxMap()
    foreach ($method in $mapMethods) {
        $content = $content -replace "world\.$method\(\)", "worldData.$method()"
    }
    $content = $content -replace 'world\.getWorldDataRegistry\(\)', 'worldDataRegistry'
    
    # Skip if no worldData usage
    if ($content -notmatch 'worldData\.') { 
        if ($content -ne $original) {
            [System.IO.File]::WriteAllText($file.FullName, $content, $utf8NoBom)
            Write-Host "Replaced only: $($file.Name)"
        }
        continue 
    }
    
    # 2. Add import if not present
    if ($content -notmatch [regex]::Escape($importLine)) {
        $importMatches = [regex]::Matches($content, "import com\.github\.ltprc\.gamepal\.[^\r\n]+[\r\n]+")
        if ($importMatches.Count -gt 0) {
            $lastImport = $importMatches[$importMatches.Count - 1]
            $insertPos = $lastImport.Index + $lastImport.Length
            $content = $content.Substring(0, $insertPos) + $importLine + "`n" + $content.Substring($insertPos)
        }
    }
    
    # 3. Add @Autowired field if not present
    if ($content -notmatch 'private WorldDataRegistry worldDataRegistry') {
        $fieldMatches = [regex]::Matches($content, '@Autowired\s+private\s+\w[\w.<>]*\s+\w+;')
        if ($fieldMatches.Count -gt 0) {
            $lastField = $fieldMatches[$fieldMatches.Count - 1]
            $insertPos = $lastField.Index + $lastField.Length
            $content = $content.Substring(0, $insertPos) + "`n`n    @Autowired`n    private WorldDataRegistry worldDataRegistry;" + $content.Substring($insertPos)
        }
    }
    
    if ($content -ne $original) {
        [System.IO.File]::WriteAllText($file.FullName, $content, $utf8NoBom)
        Write-Host "Updated: $($file.Name)"
    }
}
