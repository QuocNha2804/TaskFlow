# Windows app-image includes its own runtime. No WiX required.
. (Join-Path $PSScriptRoot 'common.ps1')
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    $mavenCommand = Get-TaskFlowMaven
    & $mavenCommand -DskipTests package
    if ($LASTEXITCODE -ne 0) { throw 'Maven package thất bại.' }
    $jpackageCommand = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin\jpackage.exe' } else { (Get-Command jpackage).Source }
    if (-not (Test-Path -LiteralPath $jpackageCommand)) { throw 'Cần JDK 21+ có jpackage.' }
    Copy-Item -LiteralPath 'target\TaskFlow-1.0-SNAPSHOT.jar' -Destination 'target\lib\TaskFlow-1.0-SNAPSHOT.jar'
    & $jpackageCommand --type app-image --name TaskFlow --app-version 1.0.0 --input target/lib --main-jar TaskFlow-1.0-SNAPSHOT.jar --main-class com.taskflow.Launcher --dest target/dist --add-modules 'java.se,jdk.unsupported,jdk.crypto.ec'
    if ($LASTEXITCODE -ne 0) { throw 'jpackage thất bại. Nếu bản cũ tồn tại, hãy đổi tên target/dist/TaskFlow rồi chạy lại.' }
    Copy-Item -LiteralPath 'src\main\resources\db.properties.example' -Destination 'target\dist\TaskFlow\db.properties.example'
    Write-Host 'Đã tạo target/dist/TaskFlow/TaskFlow.exe. Tạo db.properties bên cạnh exe trước khi mở.'
} finally { Pop-Location }
