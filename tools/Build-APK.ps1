[CmdletBinding()]
param(
    [ValidateSet('Debug','Release')]
    [string]$BuildType = 'Release'
)

$ErrorActionPreference = 'Stop'
$ProjectRoot = Split-Path -Parent $PSScriptRoot
Set-Location -LiteralPath $ProjectRoot

function Read-RequiredSecret([string]$PromptText) {
    $secure = Read-Host $PromptText -AsSecureString
    $ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
    try { return [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr) }
    finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr) }
}
function Load-EnvFile([string]$Path) {
    $map = @{}
    if (Test-Path -LiteralPath $Path) {
        foreach ($line in Get-Content -LiteralPath $Path) {
            $trim = $line.Trim()
            if ($trim -and -not $trim.StartsWith('#') -and $trim.Contains('=')) {
                $i = $trim.IndexOf('=')
                $map[$trim.Substring(0,$i).Trim()] = $trim.Substring($i+1).Trim()
            }
        }
    }
    return $map
}
function Save-EnvFile([string]$Path, [hashtable]$Map) {
    $lines = @('# Local-only configuration. This file is excluded from Git.')
    foreach ($key in @('FIREBASE_API_KEY','FIREBASE_APP_ID','FIREBASE_PROJECT_ID','GITHUB_OWNER','GITHUB_REPO','GOOGLE_WEB_CLIENT_ID')) {
        if ($Map.ContainsKey($key)) { $lines += "$key=$($Map[$key])" }
    }
    [IO.File]::WriteAllLines($Path, $lines, [Text.UTF8Encoding]::new($false))
}

Write-Host '=== Kegalle Police Contacts - Signed APK Builder ===' -ForegroundColor Cyan
$envFile = Join-Path $ProjectRoot '.env'
$config = Load-EnvFile $envFile

# Fill the exact Firebase identifiers already registered for this Android app.
if (-not $config['FIREBASE_APP_ID']) { $config['FIREBASE_APP_ID'] = '1:357052533342:android:1ed4f83ed83ca4422582cf' }
if (-not $config['FIREBASE_PROJECT_ID']) { $config['FIREBASE_PROJECT_ID'] = 'kegalle-police-contacts' }
if (-not $config['GITHUB_OWNER']) { $config['GITHUB_OWNER'] = 'skmindada-saku' }
if (-not $config['GITHUB_REPO']) { $config['GITHUB_REPO'] = 'kegalle-officers-contact' }

if ($BuildType -eq 'Release') {
    if (-not $config['FIREBASE_API_KEY'] -or $config['FIREBASE_API_KEY'] -match 'PASTE_|YOUR_') {
        $config['FIREBASE_API_KEY'] = Read-Host 'Paste Firebase Web API Key (Firebase Console > Project settings > Your apps)'
    }
    if (-not $config['GOOGLE_WEB_CLIENT_ID'] -or $config['GOOGLE_WEB_CLIENT_ID'] -match 'PASTE_|YOUR_') {
        $config['GOOGLE_WEB_CLIENT_ID'] = Read-Host 'Paste Google OAuth Web Client ID (or press Enter to configure Google sign-in later)'
    }
    if (-not $config['FIREBASE_API_KEY']) { throw 'Firebase API Key is required to build a working Release APK.' }
    Save-EnvFile $envFile $config

    $keystore = 'D:\Secure\KegallePoliceContacts\kegalle-release.jks'
    if (-not (Test-Path -LiteralPath $keystore)) { $keystore = Read-Host 'Enter full path to your permanent release JKS file' }
    if (-not (Test-Path -LiteralPath $keystore)) { throw "Release keystore not found: $keystore" }

    $env:KEYSTORE_PATH = $keystore
    $env:KEY_ALIAS = 'kegallecontacts'
    $env:STORE_PASSWORD = Read-RequiredSecret 'Enter release keystore password'
    $env:KEY_PASSWORD = Read-RequiredSecret 'Enter release key password'
}

foreach ($key in @('FIREBASE_API_KEY','FIREBASE_APP_ID','FIREBASE_PROJECT_ID','GITHUB_OWNER','GITHUB_REPO','GOOGLE_WEB_CLIENT_ID')) {
    if ($config[$key]) { [Environment]::SetEnvironmentVariable($key, $config[$key], 'Process') }
}

$gradle = Join-Path $ProjectRoot 'gradlew.bat'
if (-not (Test-Path $gradle)) { throw 'gradlew.bat is missing. Run this script from the extracted complete source package.' }
$log = Join-Path $ProjectRoot ("build-{0}.log" -f $BuildType.ToLowerInvariant())

if ($BuildType -eq 'Release') {
    Write-Host '[1/3] Running unit tests...' -ForegroundColor Yellow
    $savedEap = $ErrorActionPreference
    try {
        $ErrorActionPreference = 'Continue'
        & $gradle ':app:testDebugUnitTest' '--no-daemon' '--console=plain' *> $log
        $testExitCode = $LASTEXITCODE
    }
    finally {
        $ErrorActionPreference = $savedEap
    }
    if ($testExitCode -ne 0) { Get-Content $log -Tail 80; throw 'Unit tests failed. Release build stopped.' }
    Write-Host '[2/3] Building signed Release APK...' -ForegroundColor Yellow
    $savedEap = $ErrorActionPreference
    try {
        $ErrorActionPreference = 'Continue'
        & $gradle ':app:assembleRelease' '--no-daemon' '--console=plain' *> $log
        $releaseExitCode = $LASTEXITCODE
    }
    finally {
        $ErrorActionPreference = $savedEap
    }
    if ($releaseExitCode -ne 0) { Get-Content $log -Tail 100; throw 'Release APK build failed.' }
    $apk = Join-Path $ProjectRoot 'app\build\outputs\apk\release\app-release.apk'
} else {
    Write-Host '[1/1] Building Debug APK...' -ForegroundColor Yellow
    & $gradle ':app:assembleDebug' '--no-daemon' '--console=plain' *> $log
    if ($LASTEXITCODE -ne 0) { Get-Content $log -Tail 100; throw 'Debug APK build failed.' }
    $apk = Join-Path $ProjectRoot 'app\build\outputs\apk\debug\app-debug.apk'
}

if (-not (Test-Path -LiteralPath $apk)) { throw 'Gradle returned success but APK file was not found.' }
Write-Host "SUCCESS: $apk" -ForegroundColor Green
Get-Item -LiteralPath $apk | Select-Object FullName,Length,LastWriteTime | Format-List
Get-FileHash -LiteralPath $apk -Algorithm SHA256 | Format-List
Write-Host "Build log: $log" -ForegroundColor DarkGray
