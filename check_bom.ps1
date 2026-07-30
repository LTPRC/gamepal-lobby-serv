$srcDir = "D:\workspace-spring-tool-suite-4-4.9.0.RELEASE\gamepal-lobby-serv\src\main\java\com\github\ltprc\gamepal"
$files = Get-ChildItem -Path $srcDir -Filter "*.java" -Recurse
$bomCount = 0
foreach ($f in $files) {
    $bytes = [System.IO.File]::ReadAllBytes($f.FullName)
    if ($bytes.Length -ge 3 -and $bytes[0] -eq 0xEF -and $bytes[1] -eq 0xBB -and $bytes[2] -eq 0xBF) {
        Write-Host "BOM found: $($f.Name)"
        $bomCount++
    }
}
Write-Host "Total BOMs: $bomCount"
