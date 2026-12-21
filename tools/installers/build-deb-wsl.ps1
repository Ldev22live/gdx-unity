<#
.SYNOPSIS
  Builds the urGameForge .deb from Windows by running tools/installers/build-deb-wsl.sh in a WSL Debian or Ubuntu (TD-123).

.EXAMPLE
  powershell -ExecutionPolicy Bypass -File tools\installers\build-deb-wsl.ps1
  powershell -ExecutionPolicy Bypass -File tools\installers\build-deb-wsl.ps1 -Distro Debian
#>
param(
    # The WSL distribution to build in; empty means the default one
    [string]$Distro = ""
)
$ErrorActionPreference = "Stop"
$repo = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
$wslArgs = @()
if ($Distro -ne "") { $wslArgs += @("-d", $Distro) }

$repoInWsl = (& wsl.exe @wslArgs wslpath -a ($repo -replace '\\', '/')).Trim()
if ($LASTEXITCODE -ne 0 -or $repoInWsl -eq "") {
    throw "WSL is not ready. Install a distribution first: wsl --install -d Debian (or Ubuntu-24.04), then open it once to create a user."
}
& wsl.exe @wslArgs bash "$repoInWsl/tools/installers/build-deb-wsl.sh" "$repoInWsl"
if ($LASTEXITCODE -ne 0) { throw "The .deb build failed (exit $LASTEXITCODE); see the output above." }
Write-Host "The .deb is in $repo\editor-desktop\build\package\installer"
