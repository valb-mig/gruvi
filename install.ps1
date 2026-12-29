param([switch]$Remove)

$repo = 'valb-mig/gruvi'
$dst = Join-Path $env:LOCALAPPDATA 'Programs\gruvi'
$live = -not ([Console]::IsOutputRedirected -or $env:NO_COLOR)

function Show-Banner($text) {
    if ($live) {
        Write-Host @'

                          _
    __ _ _ __ _   ___   _(_)
   / _` | '__| | | \ \ / / |
  | (_| | |  | |_| |\ V /| |
   \__, |_|   \__,_| \_/ |_|
   |___/

'@ -ForegroundColor White
    }
    Write-Host "  $text"
    if ($live) { Write-Host '' }
}

function Invoke-Step($label, $file, $list) {
    $run = Start-Process $file -ArgumentList $list -PassThru
    $null = $run.Handle
    if (-not $live) { Write-Host "  $label" }
    $turn = 0
    while (-not $run.WaitForExit(100)) {
        if ($live) { Write-Host "`r  $('|/-\'[$turn++ % 4])  $label" -NoNewline }
    }
    if ($live) {
        $mark, $color = if ($run.ExitCode) { 'x ', 'Red' } else { 'ok', 'Green' }
        Write-Host "`r  " -NoNewline
        Write-Host $mark -ForegroundColor $color -NoNewline
        Write-Host " $label"
    }
    $run.ExitCode
}

function Get-Latest {
    $all = Invoke-RestMethod "https://api.github.com/repos/$repo/releases?per_page=50"
    ($all | Where-Object { $_.tag_name -like 'desktop-v*' -and $_.assets.name -contains 'gruvi-setup.exe' } | Select-Object -First 1).tag_name
}

function Remove-Gruvi {
    $ErrorActionPreference = 'Stop'
    $uninstall = Join-Path $dst 'unins000.exe'
    if (-not (Test-Path $uninstall)) { throw 'gruvi: não achei o gruvi instalado.' }
    Show-Banner 'Desinstalando o gruvi'
    if (Invoke-Step 'Removendo' $uninstall @('/VERYSILENT', '/SUPPRESSMSGBOXES')) {
        throw 'gruvi: não deu para desinstalar. Feche o gruvi pela bandeja e rode de novo.'
    }
    Write-Host "`ngruvi removido. Seus dados continuam em $env:APPDATA\gruvi e $env:LOCALAPPDATA\gruvi."
}

function Install-Gruvi {
    $ErrorActionPreference = 'Stop'
    if (-not [Environment]::Is64BitOperatingSystem) { throw 'gruvi: só existe build para Windows de 64 bits.' }

    $tag = $env:GRUVI_VERSION
    if (-not $tag) { $tag = try { Get-Latest } catch { $null } }
    if (-not $tag) { throw 'gruvi: não achei a versão do PC no GitHub. Confira a internet e rode de novo.' }
    Show-Banner "gruvi $($tag -replace '^desktop-v')"

    $setup = Join-Path ([IO.Path]::GetTempPath()) "gruvi-setup-$([guid]::NewGuid()).exe"
    try {
        Write-Host '  Baixando'
        $bar = if ($live) { '--progress-bar' } else { '-sS' }
        curl.exe -fL $bar "https://github.com/$repo/releases/download/$tag/gruvi-setup.exe" -o $setup
        if ($LASTEXITCODE) { throw 'gruvi: não deu para baixar. Confira a internet e rode de novo.' }
        if (Invoke-Step 'Instalando' $setup @('/VERYSILENT', '/SUPPRESSMSGBOXES', '/NORESTART')) {
            throw 'gruvi: não deu para instalar. Feche o gruvi pela bandeja e rode de novo.'
        }
    } finally {
        Remove-Item $setup -Force -ErrorAction SilentlyContinue
    }
    Write-Host "`nPronto. Abra o gruvi pelo menu Iniciar."
}

if ($Remove) { Remove-Gruvi } else { Install-Gruvi }
