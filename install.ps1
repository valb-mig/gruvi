param([switch]$Remove)

$repo = 'valb-mig/gruvi'
$root = Join-Path $env:LOCALAPPDATA 'valb-mig.gruvi'

function Stop-IfRunning {
    $open = Get-Process gruvi -ErrorAction SilentlyContinue | Where-Object { $_.Path -and $_.Path.StartsWith($root, 'OrdinalIgnoreCase') }
    if ($open) { throw 'gruvi: feche o gruvi antes (bandeja > Sair) e rode de novo.' }
}

function Remove-Gruvi {
    $ErrorActionPreference = 'Stop'
    Stop-IfRunning
    $update = Join-Path $root 'Update.exe'
    if (-not (Test-Path $update)) { throw 'gruvi: não achei o gruvi instalado.' }
    Start-Process $update -ArgumentList 'uninstall', '--silent' -Wait
    Write-Host "gruvi removido. Seus dados continuam em $env:APPDATA\gruvi e $env:LOCALAPPDATA\gruvi."
}

function Install-Gruvi {
    $ErrorActionPreference = 'Stop'
    $ProgressPreference = 'SilentlyContinue'
    if (-not [Environment]::Is64BitOperatingSystem) { throw 'gruvi: só existe build para Windows 64 bits.' }

    $tag = $env:GRUVI_VERSION
    if (-not $tag) {
        $all = Invoke-RestMethod "https://api.github.com/repos/$repo/releases?per_page=50"
        $tag = ($all | Where-Object { $_.tag_name -like 'desktop-v*' -and $_.assets.name -contains 'gruvi-setup.exe' } | Select-Object -First 1).tag_name
    }
    if (-not $tag) { throw "gruvi: não achei nenhuma release do PC para Windows em github.com/$repo/releases" }

    Stop-IfRunning
    $setup = Join-Path ([IO.Path]::GetTempPath()) "gruvi-setup-$([guid]::NewGuid()).exe"
    try {
        Write-Host "Baixando gruvi $tag..."
        Invoke-WebRequest "https://github.com/$repo/releases/download/$tag/gruvi-setup.exe" -OutFile $setup -UseBasicParsing
        Start-Process $setup -ArgumentList '--silent' -Wait
    } finally {
        Remove-Item $setup -Force -ErrorAction SilentlyContinue
    }
    Write-Host "gruvi $tag instalado. Abra pelo menu Iniciar."
}

if ($Remove) { Remove-Gruvi } else { Install-Gruvi }
