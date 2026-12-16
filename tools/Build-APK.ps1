[CmdletBinding()]
param(
    [Parameter(Mandatory = $false)]
    [ValidateSet("Debug", "Release")]
    [string]$BuildType = "Debug"
)

$ErrorActionPreference = "Stop"
$ProjectRoot = Split-Path -Parent $PSScriptRoot
Set-Location $ProjectRoot

Write-Host "=====================================================" -ForegroundColor Cyan
Write-Host " Kegalle Police Officer's Contact App - APK Builder  " -ForegroundColor Cyan
Write-Host " BuildType: $BuildType" -ForegroundColor Cyan
Write-Host "=====================================================" -ForegroundColor Cyan

function Load-PropertiesFile([string]$Path) {
    $map = @{}
    if (Test-Path $Path) {
        Get-Content $Path | ForEach-Object {
            $line = $_.Trim()
            if ($line -and -not $line.StartsWith("#") -and $line.Contains("=")) {
                $idx = $line.IndexOf("=")
                $k = $line.Substring(0, $idx).Trim()
                $v = $line.Substring($idx + 1).Trim()
                $map[$k] = $v
            }
        }
    }
    return $map
}

# 1. Verify JDK 17+
Write-Host "[1/5] Checking JDK 17+..." -ForegroundColor Yellow
$javaCmd = Get-Command java -ErrorAction SilentlyContinue
if (-not $javaCmd) {
    throw "Java (JDK 17) is not installed or not on PATH. Install JDK 17 (Temurin) and try again."
}
$javaVerOut = (& java -version 2>&1) -join "`n"
if ($javaVerOut -match 'version "(\d+)') {
    $majorVer = [int]$Matches[1]
    if ($majorVer -lt 17) {
        throw "JDK 17 or newer is required, but detected Java $majorVer."
    }
    Write-Host "  OK: Detected Java $majorVer" -ForegroundColor Green
} else {
    Write-Warning "Could not parse Java version output; continuing carefully."
}

# 2. Verify Android SDK Path
Write-Host "[2/5] Checking Android SDK..." -ForegroundColor Yellow
$localProps = Load-PropertiesFile (Join-Path $ProjectRoot "local.properties")
$envProps = Load-PropertiesFile (Join-Path $ProjectRoot ".env")

$sdkDir = $env:ANDROID_HOME
if (-not $sdkDir) { $sdkDir = $env:ANDROID_SDK_ROOT }
if (-not $sdkDir -and $localProps.ContainsKey("sdk.dir")) { $sdkDir = $localProps["sdk.dir"] }

if (-not $sdkDir -or -not (Test-Path $sdkDir)) {
    throw "Android SDK path not found. Set ANDROID_HOME or configure sdk.dir in local.properties (see local.properties.example)."
}
$env:ANDROID_HOME = $sdkDir
$env:ANDROID_SDK_ROOT = $sdkDir
Write-Host "  OK: Android SDK at $sdkDir" -ForegroundColor Green

# 3. Verify Firebase Configuration
Write-Host "[3/5] Checking Firebase & GitHub Configuration..." -ForegroundColor Yellow
$requiredKeys = @("FIREBASE_API_KEY", "FIREBASE_APP_ID", "FIREBASE_PROJECT_ID")
$missingFirebase = @()
foreach ($k in $requiredKeys) {
    $val = [Environment]::GetEnvironmentVariable($k)
    if (-not $val -and $envProps.ContainsKey($k)) { $val = $envProps[$k] }
    if (-not $val -and $localProps.ContainsKey($k)) { $val = $localProps[$k] }
    if (-not $val -or $val.StartsWith("YOUR_")) {
        $missingFirebase += $k
    }
}
if ($missingFirebase.Count -gt 0) {
    $msg = "Missing or placeholder Firebase keys: $($missingFirebase -join ', ')."
    if ($BuildType -eq "Release") {
        throw "$msg Configure .env, local.properties, or environment variables before building a Release APK."
    } else {
        Write-Warning "$msg Debug APK will launch into the Setup Required screen."
    }
} else {
    Write-Host "  OK: Firebase configuration found." -ForegroundColor Green
}

# 4. Resolve Gradle Runner (Wrapper or Official Gradle 8.9 with SHA-256 verification)
Write-Host "[4/5] Preparing Gradle..." -ForegroundColor Yellow
$gradlewBat = Join-Path $ProjectRoot "gradlew.bat"
$gradleExe = $null

if (Test-Path $gradlewBat) {
    $gradleExe = $gradlewBat
    Write-Host "  OK: Using project Gradle Wrapper ($gradlewBat)" -ForegroundColor Green
} else {
    $gradleVersion = "9.3.1"
    $expectedSha256 = "b266d5ff6b90eada6dc3b20cb090e3731302e553a27c5d3e4df1f0d76beaff06"
    $toolsCache = Join-Path $ProjectRoot ".gradle-tools"
    $gradleHome = Join-Path $toolsCache "gradle-$gradleVersion"
    $gradleBin = Join-Path $gradleHome "bin\gradle.bat"

    if (-not (Test-Path $gradleBin)) {
        New-Item -ItemType Directory -Force -Path $toolsCache | Out-Null
        $zipPath = Join-Path $toolsCache "gradle-$gradleVersion-bin.zip"
        $downloadUrl = "https://services.gradle.org/distributions/gradle-$gradleVersion-bin.zip"
        Write-Host "  Downloading official Gradle $gradleVersion from $downloadUrl..." -ForegroundColor Yellow
        Invoke-WebRequest -Uri $downloadUrl -OutFile $zipPath

        $actualHash = (Get-FileHash -Path $zipPath -Algorithm SHA256).Hash.ToLowerInvariant()
        if ($actualHash -ne $expectedSha256) {
            Remove-Item -Force $zipPath
            throw "Gradle $gradleVersion SHA-256 checksum mismatch! Expected $expectedSha256, got $actualHash."
        }
        Write-Host "  OK: SHA-256 checksum verified ($actualHash)" -ForegroundColor Green
        Expand-Archive -Path $zipPath -DestinationPath $toolsCache -Force
    }
    $gradleExe = $gradleBin
}

# 5. Execute Gradle Build
Write-Host "[5/5] Building $BuildType APK..." -ForegroundColor Yellow
if ($BuildType -eq "Debug") {
    & $gradleExe ":app:assembleDebug" "--no-daemon"
    if ($LASTEXITCODE -ne 0) { throw "Debug APK build failed with exit code $LASTEXITCODE" }
    $outApk = Join-Path $ProjectRoot "app\build\outputs\apk\debug\app-debug.apk"
    Write-Host "SUCCESS: Debug APK built at $outApk" -ForegroundColor Green
} else {
    $keystorePath = if ($env:KEYSTORE_PATH) { $env:KEYSTORE_PATH } else { $localProps["KEYSTORE_PATH"] }
    $keystorePass = if ($env:KEYSTORE_PASSWORD) { $env:KEYSTORE_PASSWORD } else { $localProps["KEYSTORE_PASSWORD"] }
    $keyAlias = if ($env:KEY_ALIAS) { $env:KEY_ALIAS } else { $localProps["KEY_ALIAS"] }
    $keyPass = if ($env:KEY_PASSWORD) { $env:KEY_PASSWORD } else { $localProps["KEY_PASSWORD"] }

    if (-not $keystorePath -or -not (Test-Path $keystorePath)) {
        throw "Release keystore file not found at '$keystorePath'. Configure KEYSTORE_PATH in local.properties or environment."
    }
    if (-not $keystorePass -or -not $keyAlias -or -not $keyPass) {
        throw "KEYSTORE_PASSWORD, KEY_ALIAS, and KEY_PASSWORD are required for Release builds."
    }

    & $gradleExe ":app:assembleRelease" "--no-daemon" `
        "-Pandroid.injected.signing.store.file=$keystorePath" `
        "-Pandroid.injected.signing.store.password=$keystorePass" `
        "-Pandroid.injected.signing.key.alias=$keyAlias" `
        "-Pandroid.injected.signing.key.password=$keyPass"

    if ($LASTEXITCODE -ne 0) { throw "Release APK build failed with exit code $LASTEXITCODE" }
    $outApk = Join-Path $ProjectRoot "app\build\outputs\apk\release\app-release.apk"
    Write-Host "SUCCESS: Signed Release APK built at $outApk" -ForegroundColor Green
}
