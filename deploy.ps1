<#
.SYNOPSIS
    Builds the Haushaltsbuch debug APK and installs + launches it on a connected Android device via ADB.

.EXAMPLE
    .\deploy.ps1
    Builds and deploys to the connected USB/Wi-Fi device.

.EXAMPLE
    .\deploy.ps1 -Wireless 192.168.1.50:38421
    Connects over Wireless Debugging, builds, installs, and launches the app.

.EXAMPLE
    .\deploy.ps1 -SkipBuild
    Installs and launches the already-built debug APK without recompiling.
#>
[CmdletBinding()]
param(
    [string]$Wireless = '192.168.178.104:40023',
    [string]$Serial,
    [switch]$SkipBuild,
    [switch]$Offline,
    [switch]$NoLaunch,
    [switch]$NonInteractive
)

$ErrorActionPreference = 'Stop'
$ProjectRoot = $PSScriptRoot
$PackageName = 'de.haushaltsbuch.expressive'
$MainActivity = "$PackageName/.MainActivity"
$ApkPath = Join-Path $ProjectRoot 'app\build\outputs\apk\debug\app-debug.apk'

function Write-Step([string]$Message) {
    Write-Host "`n==> $Message" -ForegroundColor Cyan
}

function Resolve-Gradle {
    $wrapper = Join-Path $ProjectRoot 'gradlew.bat'
    if (Test-Path $wrapper) { return $wrapper }

    $cmd = Get-Command gradle -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }

    $distsRoot = Join-Path $env:USERPROFILE '.gradle\wrapper\dists'
    if (Test-Path $distsRoot) {
        $found = Get-ChildItem -Path $distsRoot -Recurse -Filter 'gradle.bat' -ErrorAction SilentlyContinue |
            Sort-Object FullName -Descending |
            Select-Object -First 1
        if ($found) { return $found.FullName }
    }

    throw 'Gradle not found. Install Gradle, add gradlew.bat, or ensure Gradle wrapper dists exist in ~/.gradle/wrapper/dists.'
}

function Resolve-Adb {
    $cmd = Get-Command adb -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }

    $localProps = Join-Path $ProjectRoot 'local.properties'
    if (Test-Path $localProps) {
        $sdkLine = Get-Content $localProps | Where-Object { $_ -match '^sdk\.dir=' } | Select-Object -First 1
        if ($sdkLine) {
            $sdkDir = ($sdkLine -replace '^sdk\.dir=', '').Replace('\:', ':').Replace('\\', '\').Trim()
            $candidate = Join-Path $sdkDir 'platform-tools\adb.exe'
            if (Test-Path $candidate) { return $candidate }
        }
    }

    $defaultAdb = Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe'
    if (Test-Path $defaultAdb) { return $defaultAdb }

    throw 'adb.exe not found. Ensure Android SDK platform-tools is installed and on PATH or configured in local.properties.'
}

function Get-ConnectedDevices([string]$AdbExe) {
    $lines = & $AdbExe devices -l | Where-Object { $_ -and ($_ -notmatch '^List of devices') -and ($_ -notmatch '^\*') }
    $devices = @()
    foreach ($line in $lines) {
        $trimmed = $line.Trim()
        if (-not $trimmed) { continue }
        $parts = $trimmed -split '\s+'
        if ($parts.Length -ge 2) {
            $devices += [pscustomobject]@{
                Serial = $parts[0]
                State  = $parts[1]
                Info   = ($parts | Select-Object -Skip 2) -join ' '
            }
        }
    }
    return $devices
}

Push-Location $ProjectRoot
try {
    # 1. Build Debug APK
    if (-not $SkipBuild) {
        $gradleExe = Resolve-Gradle
        Write-Step "Building debug APK using $gradleExe"
        $gradleArgs = @(':app:assembleDebug')
        if ($Offline) { $gradleArgs += '--offline' }

        & $gradleExe @gradleArgs
        if ($LASTEXITCODE -ne 0) {
            throw "Gradle build failed with exit code $LASTEXITCODE."
        }
    } else {
        Write-Step 'Skipping Gradle build (-SkipBuild)'
    }

    if (-not (Test-Path $ApkPath)) {
        throw "APK not found at $ApkPath"
    }

    $apkInfo = Get-Item $ApkPath
    $apkMb = [math]::Round($apkInfo.Length / 1MB, 2)
    Write-Host "APK ready: $($apkInfo.FullName) ($apkMb MB, updated $($apkInfo.LastWriteTime.ToString('HH:mm:ss')))" -ForegroundColor Green

    # 2. Locate ADB & connect device
    $adbExe = Resolve-Adb
    Write-Step 'Checking Android device connection'

    if ($Wireless) {
        Write-Host "Connecting via Wireless ADB to $Wireless..."
        & $adbExe connect $Wireless
        if ($LASTEXITCODE -ne 0) {
            throw "Failed to connect to wireless device $Wireless."
        }
        if (-not $Serial) { $Serial = $Wireless }
    }

    $devices = Get-ConnectedDevices $adbExe
    $ready = @($devices | Where-Object { $_.State -eq 'device' })

    while ($ready.Count -eq 0) {
        $unauth = @($devices | Where-Object { $_.State -eq 'unauthorized' })
        if ($unauth.Count -gt 0) {
            Write-Warning "Device detected ($($unauth[0].Serial)) but UNAUTHORIZED. Unlock your phone and tap 'Allow USB debugging'."
        } else {
            Write-Warning 'No Android device detected via ADB.'
            Write-Host '  • USB: Plug in your phone and enable USB Debugging in Developer Options.'
            Write-Host '  • Wi-Fi: Run .\deploy.ps1 -Wireless <phone-ip>:<port> (from Wireless Debugging settings).'
        }

        if ($NonInteractive) {
            Write-Error 'Aborting deploy because no authorized ADB device is connected.'
            exit 1
        }

        $choice = Read-Host 'Connect your phone and press Enter to retry (or type q to quit)'
        if ($choice -eq 'q') { exit 1 }

        $devices = Get-ConnectedDevices $adbExe
        $ready = @($devices | Where-Object { $_.State -eq 'device' })
    }

    if ($Serial) {
        $target = $ready | Where-Object { $_.Serial -eq $Serial } | Select-Object -First 1
        if (-not $target) {
            throw "Specified device '$Serial' is not ready. Connected devices: $($ready.Serial -join ', ')"
        }
    } elseif ($ready.Count -eq 1) {
        $target = $ready[0]
    } else {
        Write-Host 'Multiple devices connected:' -ForegroundColor Yellow
        for ($i = 0; $i -lt $ready.Count; $i++) {
            Write-Host "  [$i] $($ready[$i].Serial)  $($ready[$i].Info)"
        }
        if ($NonInteractive) {
            $target = $ready[0]
            Write-Host "Non-interactive mode: defaulting to $($target.Serial)"
        } else {
            $idx = Read-Host 'Select device index'
            $target = $ready[[int]$idx]
        }
    }

    Write-Host "Target device: $($target.Serial) $($target.Info)" -ForegroundColor Green

    # 3. Install APK (keeping existing app data)
    Write-Step "Installing APK to $($target.Serial)"
    & $adbExe -s $target.Serial install -r -d $ApkPath
    if ($LASTEXITCODE -ne 0) {
        throw "ADB install failed with exit code $LASTEXITCODE."
    }

    # 4. Launch app
    if (-not $NoLaunch) {
        Write-Step "Launching $PackageName"
        & $adbExe -s $target.Serial shell am start -n $MainActivity | Out-Null
        if ($LASTEXITCODE -ne 0) {
            throw "Failed to launch $MainActivity."
        }
    }

    Write-Host "`nDone! Haushaltsbuch deployed and launched." -ForegroundColor Green
} finally {
    Pop-Location
}
