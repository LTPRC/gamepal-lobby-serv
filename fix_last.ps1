$ErrorActionPreference = "Stop"
$base = "D:\workspace-spring-tool-suite-4-4.9.0.RELEASE\gamepal-lobby-serv\src\main\java\com\github\ltprc\gamepal"

function Rep($filePath, $old, $new, $label) {
    $bytes = [System.IO.File]::ReadAllBytes($filePath)
    $c = [System.Text.Encoding]::UTF8.GetString($bytes)
    $c = $c.Replace("`r`n", "`n")
    $oldNorm = $old.Replace("`r`n", "`n")
    $newNorm = $new.Replace("`r`n", "`n")
    if ($c.Contains($oldNorm)) {
        $c = $c.Replace($oldNorm, $newNorm)
        [System.IO.File]::WriteAllBytes($filePath, [System.Text.Encoding]::UTF8.GetBytes($c))
        Write-Host "OK: $label"
    } else {
        Write-Host "SKIP: $label"
    }
}

# Show context around line 403
$f = "$base\manager\impl\MovementManagerImpl.java"
$lines = [System.IO.File]::ReadAllLines($f)
Write-Host "=== Lines 395-410 ==="
for ($i = 394; $i -lt 410 -and $i -lt $lines.Length; $i++) {
    Write-Host ("{0}: {1}" -f ($i+1), $lines[$i])
}

# Fix: add worldId as first param
Rep $f "webSocketService.resetPlayerBlockMapByUser(worldMovingBlock.getBlockInfo().getId());" "webSocketService.resetPlayerBlockMapByUser(worldId, worldMovingBlock.getBlockInfo().getId());" "MMI-reset"

Write-Host "Done"
