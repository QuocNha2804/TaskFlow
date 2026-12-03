$ErrorActionPreference = 'Stop'
function Get-TaskFlowMaven {
    $mavenCommand = Get-Command mvn -ErrorAction SilentlyContinue
    if ($mavenCommand) { return $mavenCommand.Source }
    $jetBrainsRoot = Join-Path $env:ProgramFiles 'JetBrains'
    if (Test-Path -LiteralPath $jetBrainsRoot) {
        foreach ($ide in (Get-ChildItem -LiteralPath $jetBrainsRoot -Directory)) {
            $bundledMaven = Join-Path $ide.FullName 'plugins\maven\lib\maven3\bin\mvn.cmd'
            if (Test-Path -LiteralPath $bundledMaven) { return $bundledMaven }
        }
    }
    throw 'Chưa tìm thấy Maven. Cài Maven vào PATH hoặc dùng Maven panel trong IntelliJ IDEA.'
}
