$basePath = "D:\workspace-spring-tool-suite-4-4.9.0.RELEASE\gamepal-lobby-serv\src\main\java\com\github\ltprc\gamepal"
$importLine = "import com.github.ltprc.gamepal.registry.WorldDataRegistry;"
$fieldBlock = "`n    @Autowired`n    private WorldDataRegistry worldDataRegistry;"
$worldDataDecl = "        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());"

$files = Get-ChildItem -Recurse -Filter "*.java" -Path "$basePath\manager\impl","$basePath\service\impl","$basePath\task"

foreach ($file in $files) {
    $content = Get-Content $file.FullName -Raw
    $original = $content
    
    # Skip if file doesn't use worldData
    if ($content -notmatch 'worldData\.') { continue }
    
    # 1. Add import if not present
    if ($content -notmatch [regex]::Escape($importLine)) {
        # Find the last gamepal import line and add after it
        $importMatches = [regex]::Matches($content, "import com\.github\.ltprc\.gamepal\.[^\r\n]+[\r\n]+")
        if ($importMatches.Count -gt 0) {
            $lastImport = $importMatches[$importMatches.Count - 1]
            $insertPos = $lastImport.Index + $lastImport.Length
            $content = $content.Substring(0, $insertPos) + $importLine + "`n" + $content.Substring($insertPos)
        }
    }
    
    # 2. Add @Autowired field if not present
    if ($content -notmatch 'private WorldDataRegistry worldDataRegistry') {
        # Find the last @Autowired private field declaration
        $fieldMatches = [regex]::Matches($content, '@Autowired\s+private\s+\w[\w.<>]*\s+\w+;')
        if ($fieldMatches.Count -gt 0) {
            $lastField = $fieldMatches[$fieldMatches.Count - 1]
            $insertPos = $lastField.Index + $lastField.Length
            $content = $content.Substring(0, $insertPos) + $fieldBlock + $content.Substring($insertPos)
        }
    }
    
    # 3. Add worldData declaration in methods that use worldData
    # Find all methods with GameWorld world parameter that use worldData
    # Pattern: method signature containing "GameWorld world" followed by { then uses worldData
    $methodPattern = '(?m)(public|private|protected)\s+\w[\w.<>,\s\[\]]*\s+\w+\s*\([^)]*GameWorld\s+world[^)]*\)\s*\{[\r\n]+'
    $methodMatches = [regex]::Matches($content, $methodPattern)
    
    # Process in reverse to maintain positions
    $positions = @()
    foreach ($m in $methodMatches) {
        $afterBrace = $m.Index + $m.Length
        # Check if this method body uses worldData and doesn't already declare it
        $nextMethodStart = $content.IndexOf("`n    @", $afterBrace)
        if ($nextMethodStart -lt 0) { $nextMethodStart = $content.IndexOf("`n    public", $afterBrace) }
        if ($nextMethodStart -lt 0) { $nextMethodStart = $content.Length }
        
        $methodBody = $content.Substring($afterBrace, [Math]::Min($nextMethodStart - $afterBrace, 5000))
        if ($methodBody -match 'worldData\.' -and $methodBody -notmatch 'WorldDataRegistry\.WorldData worldData') {
            $positions += $afterBrace
        }
    }
    
    # Also find methods where world is obtained from service
    $serviceWorldPattern = '(?m)(GameWorld\s+world\s*=\s*userService\.getWorldByUserCode\([^)]+\);[\r\n]+)'
    $serviceMatches = [regex]::Matches($content, $serviceWorldPattern)
    foreach ($m in $serviceMatches) {
        $afterLine = $m.Index + $m.Length
        # Check if the surrounding method uses worldData
        $methodStart = $content.LastIndexOf("{", $m.Index)
        $nextMethodStart = $content.IndexOf("`n    @", $afterLine)
        if ($nextMethodStart -lt 0) { $nextMethodStart = $content.IndexOf("`n    public", $afterLine) }
        if ($nextMethodStart -lt 0) { $nextMethodStart = $content.Length }
        
        $methodBody = $content.Substring($afterLine, [Math]::Min($nextMethodStart - $afterLine, 5000))
        if ($methodBody -match 'worldData\.' -and $methodBody -notmatch 'WorldDataRegistry\.WorldData worldData') {
            if ($positions -notcontains $afterLine) {
                $positions += $afterLine
            }
        }
    }
    
    # Sort positions descending and insert
    $positions = $positions | Sort-Object -Descending -Unique
    foreach ($pos in $positions) {
        $content = $content.Substring(0, $pos) + $worldDataDecl + "`n" + $content.Substring($pos)
    }
    
    if ($content -ne $original) {
        Set-Content -Path $file.FullName -Value $content -NoNewline
        Write-Host "Updated: $($file.Name) - added $($positions.Count) worldData declarations"
    }
}
