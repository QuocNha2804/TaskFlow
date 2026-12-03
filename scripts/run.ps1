. (Join-Path $PSScriptRoot 'common.ps1')
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    $mavenCommand = Get-TaskFlowMaven
    & $mavenCommand javafx:run
    if ($LASTEXITCODE -ne 0) { throw 'Không chạy được TaskFlow. Xem lỗi Maven phía trên.' }
} finally { Pop-Location }
