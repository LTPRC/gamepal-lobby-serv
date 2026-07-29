$basePath = "D:\workspace-spring-tool-suite-4-4.9.0.RELEASE\gamepal-lobby-serv\src\main\java\com\github\ltprc\gamepal"
$utf8NoBom = New-Object System.Text.UTF8Encoding $false
$decl = '        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());'

$files = Get-ChildItem -Recurse -Filter "*.java" -Path "$basePath\manager\impl","$basePath\service\impl","$basePath\task"

foreach ($file in $files) {
    $content = [System.IO.File]::ReadAllText($file.FullName, $utf8NoBom)
    $original = $content
    
    # Skip if no worldData usage
    if ($content -notmatch 'worldData\.') { continue }
    
    # Add import if not present
    $importLine = 'import com.github.ltprc.gamepal.registry.WorldDataRegistry;'
    if ($content -notmatch [regex]::Escape($importLine)) {
        $lastImport = [regex]::Matches($content, "import com\.github\.ltprc\.gamepal\.[^\r\n]+[\r\n]+") | Select-Object -Last 1
        if ($lastImport.Count -gt 0) {
            $pos = $lastImport[0].Index + $lastImport[0].Length
            $content = $content.Substring(0, $pos) + $importLine + "`n" + $content.Substring($pos)
        }
    }
    
    # Add @Autowired field if not present
    if ($content -notmatch 'private WorldDataRegistry worldDataRegistry') {
        $fieldMatches = [regex]::Matches($content, '@Autowired\s+private\s+\w[\w.<>]*\s+\w+;')
        if ($fieldMatches.Count -gt 0) {
            $lastField = $fieldMatches[$fieldMatches.Count - 1]
            $pos = $lastField.Index + $lastField.Length
            $content = $content.Substring(0, $pos) + "`n`n    @Autowired`n    private WorldDataRegistry worldDataRegistry;" + $content.Substring($pos)
        }
    }
    
    # Now add worldData declarations in methods that use worldData but don't have the declaration
    # Strategy: Find method signatures that have GameWorld world parameter, then check if worldData is used
    # without being declared in that method scope
    
    # Pattern 1: Methods with GameWorld world parameter
    # Match: (public/private/protected) ... methodName(... GameWorld world ...) { \n
    # Then check if next non-empty line is NOT the worldData declaration
    $methodPattern = '(?m)^(\s+(?:public|private|protected)\s+\S+(?:<[^>]+>)?\s+\w+\s*\([^)]*GameWorld\s+world[^)]*\)\s*\{)\s*$'
    $content = [regex]::Replace($content, $methodPattern, {
        param($m)
        $methodSig = $m.Groups[1].Value
        $afterSig = $m.Index + $m.Length
        # Check if worldData declaration already follows
        $rest = $content.Substring($afterSig, [Math]::Min(200, $content.Length - $afterSig))
        if ($rest -match '^\s*WorldDataRegistry\.WorldData\s+worldData') {
            return $m.Value  # Already has declaration
        }
        # Check if this method body uses worldData
        $bodyEnd = $content.IndexOf("`n    }`n", $afterSig)
        if ($bodyEnd -lt 0) { $bodyEnd = $content.IndexOf("`n    @", $afterSig) }
        if ($bodyEnd -lt 0) { $bodyEnd = [Math]::Min($afterSig + 2000, $content.Length) }
        $body = $content.Substring($afterSig, $bodyEnd - $afterSig)
        if ($body -match 'worldData\.') {
            return $methodSig + "`n" + '        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());'
        }
        return $m.Value
    })
    
    # Pattern 2: Methods that get world from userService.getWorldByUserCode
    # Look for: GameWorld world = userService.getWorldByUserCode(userCode);
    # followed by null check, then worldData usage without declaration
    # We need to add declaration after the null check block
    
    if ($content -match 'GameWorld world = userService\.getWorldByUserCode') {
        # Find patterns like:
        # if (null == world) { ... return; }
        # <--- insert here if worldData is used after
        $nullCheckPattern = '(?s)(if\s*\(null\s*==\s*world\)\s*\{[^}]*return[^}]*\})\s*\n'
        $content = [regex]::Replace($content, $nullCheckPattern, {
            param($m)
            $afterBlock = $m.Index + $m.Length
            $rest = $content.Substring($afterBlock, [Math]::Min(200, $content.Length - $afterBlock))
            if ($rest -match '^\s*WorldDataRegistry\.WorldData\s+worldData') {
                return $m.Value  # Already has declaration
            }
            if ($rest -match 'worldData\.') {
                return $m.Value + "        WorldDataRegistry.WorldData worldData = worldDataRegistry.getWorldData(world.getId());`n"
            }
            return $m.Value
        })
    }
    
    if ($content -ne $original) {
        [System.IO.File]::WriteAllText($file.FullName, $content, $utf8NoBom)
        Write-Host "Updated: $($file.Name)"
    }
}
Write-Host "Done!"
