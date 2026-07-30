Set-Location 'D:\workspace-spring-tool-suite-4-4.9.0.RELEASE\gamepal-lobby-serv'
$result = mvn compile -q 2>&1
if ($LASTEXITCODE -eq 0) {
    Write-Host "BUILD SUCCESS - 0 errors!"
} else {
    Write-Host "BUILD FAILED"
    $result | Select-String 'ERROR'
}
