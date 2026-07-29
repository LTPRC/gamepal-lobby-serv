$basePath = "D:\workspace-spring-tool-suite-4-4.9.0.RELEASE\gamepal-lobby-serv\src\main\java\com\github\ltprc\gamepal"
$importLine = "import com.github.ltprc.gamepal.registry.WorldDataRegistry;"

$files = Get-ChildItem -Recurse -Filter "*.java" -Path "$basePath\manager\impl","$basePath\service\impl","$basePath\task"

foreach ($file in $files) {
    $content = Get-Content $file.FullName -Raw
    $original = $content
    
    # Skip if file doesn't use worldData
    if ($content -notmatch 'worldData\.') { continue }
    
    # 1. Add import if not present
    if ($content -notmatch [regex]::Escape($importLine)) {
        $importMatches = [regex]::Matches($content, "import com\.github\.ltprc\.gamepal\.[^\r\n]+[\r\n]+")
        if ($importMatches.Count -gt 0) {
            $lastImport = $importMatches[$importMatches.Count - 1]
            $insertPos = $lastImport.Index + $lastImport.Length
            $content = $content.Substring(0, $insertPos) + $importLine + "`n" + $content.Substring($insertPos)
        }
    }
    
    # 2. Add @Autowired field if not present
    if ($content -notmatch 'private WorldDataRegistry worldDataRegistry') {
        $fieldMatches = [regex]::Matches($content, '@Autowired\s+private\s+\w[\w.<>]*\s+\w+;')
        if ($fieldMatches.Count -gt 0) {
            $lastField = $fieldMatches[$fieldMatches.Count - 1]
            $insertPos = $lastField.Index + $lastField.Length
            $content = $content.Substring(0, $insertPos) + "`n`n    @Autowired`n    private WorldDataRegistry worldDataRegistry;" + $content.Substring($insertPos)
        }
    }
    
    if ($content -ne $original) {
        Set-Content -Path $file.FullName -Value $content -NoNewline
        Write-Host "Updated: $($file.Name)"
    }
}
