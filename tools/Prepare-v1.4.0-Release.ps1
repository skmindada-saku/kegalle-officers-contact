<#
.SYNOPSIS
    Kegalle Police Officer's Contact App v1.4.0 — ආරක්ෂිත Local පෙර-සූදානම් (Preparation) Script එක

.DESCRIPTION
    මෙම Script එක සිදු කරනුයේ:
      1. වත්මන් ව්‍යාපෘතියේ කාල-මුද්‍රිත පිටුබලයක් (Timestamped Backup) සෑදීම.
      2. වෙනම වැඩ කරන පිටපතක් (Separate Working Copy) සූදානම් කිරීම.
      3. දැනට පවතින Local Debug Key (`debug.keystore`) ගොනුව ඇත්නම් එය වෙනස් නොකර සුරක්ෂිතව තබා ගැනීම (කිසිවිටෙක Production Release Keystore එකක් අලුතින් සාදන්නේ හෝ වෙනස් කරන්නේ නැත).
      4. වෙනම වැඩ පිටපත තුළ Unit/Robolectric පරීක්ෂණ (`:app:testDebugUnitTest`) සහ Local Debug APK Build (`:app:assembleDebug`) ධාවනය කිරීම.

    ආරක්ෂණ සීමාවන් (Safety Rules):
      - GitHub වෙත Push කිරීම සිදු නොකරයි.
      - Git Tag නිර්මාණය කිරීම හෝ GitHub Release ප්‍රකාශයට පත් කිරීම සිදු නොකරයි.
      - Firebase Rules හෝ Firestore දත්ත Deploy/වෙනස් කිරීම සිදු නොකරයි.
      - Production Release Keystore (`.jks`) ජනනය කිරීම හෝ පිටපත් කිරීම සිදු නොකරයි.

.EXAMPLE (සිංහල භාවිත උපදෙස් - Windows PowerShell)
    # 1. පෙරනිමි ස්ථානයේ Backup සහ Working Copy සාදා Tests + Debug Build ධාවනය කිරීම:
    powershell -ExecutionPolicy Bypass -File .\tools\Prepare-v1.4.0-Release.ps1

    # 2. Backup සහ Working Copy සඳහා වෙනත් Folder ලබා දීම:
    powershell -ExecutionPolicy Bypass -File .\tools\Prepare-v1.4.0-Release.ps1 -WorkingCopyRoot "D:\Work\KegallePrep" -BackupRoot "D:\Backups\Kegalle"

    # 3. Debug APK Build නොකර Unit/Robolectric Tests පමණක් ධාවනය කිරීම:
    powershell -ExecutionPolicy Bypass -File .\tools\Prepare-v1.4.0-Release.ps1 -SkipDebugApk
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $false)]
    [string]$WorkingCopyRoot = "",

    [Parameter(Mandatory = $false)]
    [string]$BackupRoot = "",

    [Parameter(Mandatory = $false)]
    [switch]$SkipDebugApk
)

$ErrorActionPreference = "Stop"

$ProjectRoot = Split-Path -Parent $PSScriptRoot
$ParentDir = Split-Path -Parent $ProjectRoot
$Timestamp = Get-Date -Format "yyyyMMdd-HHmmss"

if ([string]::IsNullOrWhiteSpace($WorkingCopyRoot)) {
    $WorkingCopyRoot = Join-Path $ParentDir "kegalle-v1.4.0-working-copies"
}
if ([string]::IsNullOrWhiteSpace($BackupRoot)) {
    $BackupRoot = Join-Path $ParentDir "kegalle-v1.4.0-backups"
}

$BackupDir = Join-Path $BackupRoot "kegalle-police-contacts-backup-$Timestamp"
$WorkingCopyDir = Join-Path $WorkingCopyRoot "kegalle-police-contacts-v1.4.0-$Timestamp"

Write-Host "=================================================================" -ForegroundColor Cyan
Write-Host " Kegalle Police Contacts v1.4.0 - Local Release Prep (Safe Mode) " -ForegroundColor Cyan
Write-Host "=================================================================" -ForegroundColor Cyan

# 1. Gradle versionName / versionCode පරීක්ෂාව
$GradleAppFile = Join-Path $ProjectRoot "app\build.gradle.kts"
if (-not (Test-Path -LiteralPath $GradleAppFile)) {
    throw "app\build.gradle.kts ගොනුව හමු නොවීය: $GradleAppFile"
}
$GradleContent = Get-Content -LiteralPath $GradleAppFile -Raw
$VerMatch = [regex]::Match($GradleContent, 'versionName\s*=\s*"([^"]+)"')
$CodeMatch = [regex]::Match($GradleContent, 'versionCode\s*=\s*([0-9]+)')
$VerName = if ($VerMatch.Success) { $VerMatch.Groups[1].Value } else { "unknown" }
$VerCode = if ($CodeMatch.Success) { $CodeMatch.Groups[1].Value } else { "unknown" }
Write-Host "[1/5] හඳුනාගත් අනුවාදය: v$VerName (versionCode = $VerCode)" -ForegroundColor Yellow

# 2. Local Debug Key සුරක්ෂිතතාව පරීක්ෂා කිරීම (කිසිවිටෙක Production Keystore අතපත නොගසයි)
$ProjectDebugKey = Join-Path $ProjectRoot "debug.keystore"
$UserDebugKey = Join-Path $env:USERPROFILE ".android\debug.keystore"
if (Test-Path -LiteralPath $ProjectDebugKey) {
    Write-Host "[2/5] Local Debug Key හමු විය (සුරක්ෂිතව තබා ගනී): $ProjectDebugKey" -ForegroundColor Green
} elseif (Test-Path -LiteralPath $UserDebugKey) {
    Write-Host "[2/5] පරිශීලක Android Debug Key හමු විය (සුරක්ෂිතව තබා ගනී): $UserDebugKey" -ForegroundColor Green
} else {
    Write-Host "[2/5] දැනට local debug.keystore ගොනුවක් නැත; Gradle සාමාන්‍ය debug පෙරනිමිය භාවිත කරනු ඇත." -ForegroundColor Gray
}

function Copy-CleanProjectTree {
    param(
        [Parameter(Mandatory = $true)][string]$SourceDir,
        [Parameter(Mandatory = $true)][string]$TargetDir,
        [Parameter(Mandatory = $false)][bool]$PreserveLocalDebugKey = $false
    )
    New-Item -ItemType Directory -Force -Path $TargetDir | Out-Null

    $ExcludedDirs = @(
        ".git", ".gradle", "build", ".idea", ".aistudio", ".build-outputs", ".kotlin", ".gradle-tools"
    )
    $ExcludedFiles = @(
        ".env", "local.properties", "google-services.json",
        "*.jks", "*.keystore", "*.p12", "*.pfx", "*.pem", "*.key", "*.bak",
        "debug.keystore.base64", "Build-APK.ps1.before-powershell-fix.bak"
    )

    $RoboArgs = @(
        $SourceDir,
        $TargetDir,
        "/E",
        "/NFL", "/NDL", "/NJH", "/NJS", "/NC", "/NS",
        "/XD"
    ) + $ExcludedDirs + @("/XF") + $ExcludedFiles

    & robocopy @RoboArgs | Out-Null
    # Robocopy exit codes 0-7 indicate success
    if ($LASTEXITCODE -gt 7) {
        throw "Robocopy පිටපත් කිරීම අසාර්ථක විය (Exit code: $LASTEXITCODE)"
    }

    # Robocopy මඟින් nested app\build වැනි folder ඉතිරි වී ඇත්නම් ඉවත් කරන්න
    $NestedAppBuild = Join-Path $TargetDir "app\build"
    if (Test-Path -LiteralPath $NestedAppBuild) {
        Remove-Item -LiteralPath $NestedAppBuild -Recurse -Force
    }

    # Debug key එක පමණක් (පවතී නම්) working copy වෙත ආරක්ෂිතව සුරකින්න (Production release key කිසිවිටෙක පිටපත්/සාදන්නේ නැත)
    if ($PreserveLocalDebugKey) {
        $SrcDebug = Join-Path $SourceDir "debug.keystore"
        if (Test-Path -LiteralPath $SrcDebug) {
            Copy-Item -LiteralPath $SrcDebug -Destination (Join-Path $TargetDir "debug.keystore") -Force
        }
    }
}

# 3. කාල-මුද්‍රිත පිටුබලය (Timestamped Backup) සෑදීම
Write-Host "[3/5] Timestamped Backup නිර්මාණය වෙමින් පවතී -> $BackupDir" -ForegroundColor Yellow
Copy-CleanProjectTree -SourceDir $ProjectRoot -TargetDir $BackupDir -PreserveLocalDebugKey $true
Write-Host "  OK: Backup සාර්ථකයි." -ForegroundColor Green

# 4. වෙනම වැඩ කරන පිටපත (Separate Working Copy) සෑදීම
Write-Host "[4/5] වෙනම Working Copy නිර්මාණය වෙමින් පවතී -> $WorkingCopyDir" -ForegroundColor Yellow
Copy-CleanProjectTree -SourceDir $ProjectRoot -TargetDir $WorkingCopyDir -PreserveLocalDebugKey $true
Write-Host "  OK: Working Copy සාර්ථකයි." -ForegroundColor Green

# 5. වෙනම Working Copy තුළ Local Tests සහ Debug Build ධාවනය කිරීම
Write-Host "[5/5] Working Copy තුළ Unit/Robolectric Tests ධාවනය වෙමින් පවතී..." -ForegroundColor Yellow
Push-Location -LiteralPath $WorkingCopyDir
try {
    $GradleCmd = if (Test-Path -LiteralPath (Join-Path $WorkingCopyDir "gradlew.bat")) {
        Join-Path $WorkingCopyDir "gradlew.bat"
    } else {
        "gradle"
    }

    & $GradleCmd ":app:testDebugUnitTest" "--no-daemon"
    if ($LASTEXITCODE -ne 0) {
        throw "Unit / Robolectric පරීක්ෂණ අසාර්ථක විය (Exit code: $LASTEXITCODE)."
    }
    Write-Host "  OK: සියලු Unit සහ Robolectric පරීක්ෂණ සමත් විය." -ForegroundColor Green

    if (-not $SkipDebugApk) {
        Write-Host "  Local Debug APK Build ධාවනය වෙමින් පවතී..." -ForegroundColor Yellow
        & $GradleCmd ":app:assembleDebug" "--no-daemon"
        if ($LASTEXITCODE -ne 0) {
            throw "Local Debug APK Build අසාර්ථක විය (Exit code: $LASTEXITCODE)."
        }
        $DebugApk = Join-Path $WorkingCopyDir "app\build\outputs\apk\debug\app-debug.apk"
        Write-Host "  OK: Debug APK සාර්ථකව නිපදවන ලදී -> $DebugApk" -ForegroundColor Green
    } else {
        Write-Host "  -SkipDebugApk ලබා දී ඇති බැවින් Debug APK Build මඟ හැර ඇත." -ForegroundColor Gray
    }
} finally {
    Pop-Location
}

Write-Host ""
Write-Host "=================================================================" -ForegroundColor Green
Write-Host " සූදානම් කිරීම සාර්ථකයි (Local Preparation Completed)" -ForegroundColor Green
Write-Host "=================================================================" -ForegroundColor Green
Write-Host "Backup ස්ථානය       : $BackupDir"
Write-Host "Working Copy ස්ථානය : $WorkingCopyDir"
Write-Host "සටහන: මෙම Script එක GitHub Push, Tag, Release, හෝ Firebase Deploy කිසිවක් සිදු කර නොමැත." -ForegroundColor Cyan
