param([switch]$Remove)

$repo = 'valb-mig/gruvi'
$dst = Join-Path $env:LOCALAPPDATA 'Programs\gruvi'
$lnk = Join-Path ([Environment]::GetFolderPath('Programs')) 'gruvi.lnk'
$scheme = 'HKCU:\Software\Classes\gruvi'

function Stop-IfRunning {
    $open = Get-Process gruvi -ErrorAction SilentlyContinue | Where-Object { $_.Path -and $_.Path.StartsWith($dst, 'OrdinalIgnoreCase') }
    if ($open) { throw 'gruvi: feche o gruvi antes (bandeja > Sair) e rode de novo.' }
}

function Remove-Gruvi {
    $ErrorActionPreference = 'Stop'
    Stop-IfRunning
    Remove-Item $dst, $lnk -Recurse -Force -ErrorAction SilentlyContinue
    Remove-Item $scheme -Recurse -Force -ErrorAction SilentlyContinue
    Write-Host "gruvi removido. Seus dados continuam em $env:APPDATA\gruvi e $env:LOCALAPPDATA\gruvi."
}

function Install-Gruvi {
    $ErrorActionPreference = 'Stop'
    $ProgressPreference = 'SilentlyContinue'
    if (-not [Environment]::Is64BitOperatingSystem) { throw 'gruvi: só existe build para Windows 64 bits.' }

    $tag = $env:GRUVI_VERSION
    if (-not $tag) {
        $all = Invoke-RestMethod "https://api.github.com/repos/$repo/releases?per_page=50"
        $tag = ($all | Where-Object { $_.tag_name -like 'desktop-v*' -and $_.assets.name -contains 'gruvi-windows.zip' } | Select-Object -First 1).tag_name
    }
    if (-not $tag) { throw "gruvi: não achei nenhuma release do PC para Windows em github.com/$repo/releases" }

    Stop-IfRunning
    $tmp = Join-Path ([IO.Path]::GetTempPath()) ('gruvi-' + [guid]::NewGuid())
    New-Item -ItemType Directory $tmp | Out-Null
    try {
        Write-Host "Baixando gruvi $tag..."
        Invoke-WebRequest "https://github.com/$repo/releases/download/$tag/gruvi-windows.zip" -OutFile "$tmp\gruvi.zip" -UseBasicParsing
        Remove-Item $dst -Recurse -Force -ErrorAction SilentlyContinue
        New-Item -ItemType Directory -Force (Split-Path $dst) | Out-Null
        Expand-Archive "$tmp\gruvi.zip" (Split-Path $dst) -Force
    } finally {
        Remove-Item $tmp -Recurse -Force -ErrorAction SilentlyContinue
    }

    $exe = Join-Path $dst 'gruvi.exe'
    $s = (New-Object -ComObject WScript.Shell).CreateShortcut($lnk)
    $s.TargetPath = $exe
    $s.WorkingDirectory = $dst
    $s.IconLocation = "$exe,0"
    $s.Save()

    Write-Host "gruvi $tag instalado. Abra pelo menu Iniciar."
}

if ($Remove) { Remove-Gruvi } else { Install-Gruvi }
