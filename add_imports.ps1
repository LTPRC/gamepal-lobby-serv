$basePath = "D:\workspace-spring-tool-suite-4-4.9.0.RELEASE\gamepal-lobby-serv\src\main\java\com\github\ltprc\gamepal"

# Files that need WorldDataRegistry import + field injection
$files = Get-ChildItem -Recurse -Filter "*.java" -Path "$basePath\manager\impl","$basePath\service\impl","$basePath\task"

foreach ($file in $files) {
    $content = Get-Content $file.FullName -Raw
    $original = $content
    
    # Skip if file doesn't use worldData
    if ($content -notmatch 'worldData\.') { continue }
    
    # Skip if already has WorldDataRegistry import (excluding WorldDataRegistry.java itself)
    $hasImport = $content -match 'import com\.github\.ltprc\.gamepal\.registry\.WorldDataRegistry;'
    
    # Add import if needed
    if (-not $hasImport) {
        # Add after the last existing gamepal import
        $content = $content -replace '(import com\.github\.ltprc\.gamepal\.[^\n]*\n)(?!import com\.github\.ltprc\.gamepal\.)', "`$1import com.github.ltprc.gamepal.registry.WorldDataRegistry;`n"
    }
    
    # Check if file needs @Autowired field (has class body with @Autowired or @Component/@Service)
    $hasField = $content -match 'private WorldDataRegistry worldDataRegistry'
    
    if (-not $hasField -and $content -match '@(Component|Service)\s*\n\s*public class') {
        # Find the last @Autowired field block and add after it
        # Look for pattern: last @Autowired ... ; before methods
        $lastAutowiredMatch = [regex]::Matches($content, '@Autowired\s+private\s+\w+\s+\w+;') | Select-Object -Last 1
        if ($lastAutowiredMatch.Count -gt 0) {
            $insertPos = $lastAutowiredMatch[0].Index + $lastAutowiredMatch[0].Length
            $before = $content.Substring(0, $insertPos)
            $after = $content.Substring($insertPos)
            $content = $before + "`n`n    @Autowired`n    private WorldDataRegistry worldDataRegistry;" + $after
        }
    }
    
    if ($content -ne $original) {
        Set-Content -Path $file.FullName -Value $content -NoNewline
        Write-Host "Added import/field: $($file.Name)"
    }
}
