[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [ValidateNotNullOrEmpty()]
    [string]$SourceZipPath,

    [Parameter(Mandatory = $false)]
    [string]$WorkspaceRoot = 'D:\KegalleContacts\Validation'
)

$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'

function Stop-WithMessage([string]$Message) {
    Write-Host "ERROR: $Message" -ForegroundColor Red
    throw $Message
}

function Invoke-RedirectedProcess {
    param(
        [Parameter(Mandatory = $true)][string]$FilePath,
        [Parameter(Mandatory = $true)][string]$ArgumentLine,
        [Parameter(Mandatory = $true)][string]$WorkingDirectory,
        [Parameter(Mandatory = $true)][string]$StdOutPath,
        [Parameter(Mandatory = $true)][string]$StdErrPath
    )
    # Start-Process captures native stdout/stderr without PowerShell 5.1
    # misclassifying a program's normal stderr output as a terminating error.
    $p = Start-Process -FilePath $FilePath -ArgumentList $ArgumentLine -WorkingDirectory $WorkingDirectory `
        -RedirectStandardOutput $StdOutPath -RedirectStandardError $StdErrPath `
        -NoNewWindow -Wait -PassThru
    return $p.ExitCode
}

Write-Host 'Kegalle Police Contacts v1.4.0 - SAFE VALIDATION (PowerShell 5.1 compatible)' -ForegroundColor Cyan
Write-Host 'Runs unit tests and a DEBUG APK build only. No GitHub/Firebase publishing.' -ForegroundColor Yellow

if (-not (Test-Path -LiteralPath $SourceZipPath -PathType Leaf)) {
    Stop-WithMessage "Source ZIP not found: $SourceZipPath"
}
$zipPath = (Resolve-Path -LiteralPath $SourceZipPath).Path

Add-Type -AssemblyName System.IO.Compression.FileSystem
$archive = [System.IO.Compression.ZipFile]::OpenRead($zipPath)
try {
    $entryNames = @($archive.Entries | ForEach-Object { $_.FullName.Replace('\', '/') })
    $required = @('app/build.gradle.kts', 'gradlew.bat', 'gradle/wrapper/gradle-wrapper.jar', 'gradle/wrapper/gradle-wrapper.properties', 'gradle/libs.versions.toml')
    foreach ($item in $required) {
        if (-not ($entryNames -contains $item)) {
            Stop-WithMessage "Required project file missing from ZIP: $item"
        }
    }
    foreach ($entry in $entryNames) {
        if ([System.IO.Path]::IsPathRooted($entry) -or $entry -match '(^|/)\.\.(/|$)') {
            Stop-WithMessage "Unsafe ZIP path detected: $entry"
        }
    }
    $forbidden = @($entryNames | Where-Object {
        $leaf = ($_ -split '/')[-1].ToLowerInvariant()
        ($leaf -eq '.env') -or
        ($leaf -eq 'local.properties') -or
        ($leaf -eq 'google-services.json') -or
        ($leaf -match '\.(jks|keystore|p12|pfx|pem|key)$') -or
        ($leaf -match '^service-account.*\.json$')
    })
    if ($forbidden.Count -gt 0) {
        Stop-WithMessage ('ZIP contains prohibited private files: ' + ($forbidden -join ', '))
    }
    Write-Host "ZIP integrity / required files: OK ($($entryNames.Count) entries)" -ForegroundColor Green
}
finally {
    $archive.Dispose()
}

# Read Java version safely: java -version normally writes to STDERR.
$javaCommand = Get-Command java.exe -ErrorAction SilentlyContinue
if (-not $javaCommand) { $javaCommand = Get-Command java -ErrorAction SilentlyContinue }
if (-not $javaCommand) { Stop-WithMessage 'JDK 17 or newer is required. Install JDK 17+ and reopen PowerShell.' }
$tempRoot = Join-Path ([System.IO.Path]::GetTempPath()) ('KegalleV140_' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $tempRoot -Force | Out-Null
$javaOut = Join-Path $tempRoot 'java.stdout.txt'
$javaErr = Join-Path $tempRoot 'java.stderr.txt'
try {
    $javaExit = Invoke-RedirectedProcess -FilePath $javaCommand.Source -ArgumentLine '-version' `
        -WorkingDirectory $tempRoot -StdOutPath $javaOut -StdErrPath $javaErr
    $javaOutput = ((@(Get-Content -LiteralPath $javaOut -ErrorAction SilentlyContinue) + @(Get-Content -LiteralPath $javaErr -ErrorAction SilentlyContinue)) -join "`n")
    $javaMajor = $null
    if ($javaOutput -match 'version "(\d+)') { $javaMajor = [int]$Matches[1] }
    elseif ($javaOutput -match 'openjdk\s+(\d+)') { $javaMajor = [int]$Matches[1] }
    if ($javaExit -ne 0 -or $null -eq $javaMajor -or $javaMajor -lt 17) {
        Stop-WithMessage "JDK 17 or newer is required. Exit=$javaExit; detected output: $javaOutput"
    }
    Write-Host "Java check: OK (major version $javaMajor)" -ForegroundColor Green
}
finally {
    Remove-Item -LiteralPath $tempRoot -Recurse -Force -ErrorAction SilentlyContinue
}

$sdkDir = $env:ANDROID_HOME
if (-not $sdkDir) { $sdkDir = $env:ANDROID_SDK_ROOT }
if (-not $sdkDir) {
    $defaultSdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
    if (Test-Path -LiteralPath $defaultSdk) { $sdkDir = $defaultSdk }
}
if (-not $sdkDir -or -not (Test-Path -LiteralPath $sdkDir)) {
    Stop-WithMessage 'Android SDK path not found. Set ANDROID_HOME or install Android Studio and Android SDK.'
}

# Accept both versioned API 37.0 folder and the older alias if present.
$platformCandidates = @(
    (Join-Path $sdkDir 'platforms\android-37.0\android.jar'),
    (Join-Path $sdkDir 'platforms\android-37\android.jar')
)
$platformJar = $platformCandidates | Where-Object { Test-Path -LiteralPath $_ } | Select-Object -First 1
if (-not $platformJar) {
    Stop-WithMessage 'Android SDK Platform 37.0 is missing. Install SDK Platforms > Android 17 / API 37.0 (package platforms;android-37.0).'
}

# AGP 9.1.1 uses Build Tools 36.0.0 by default for this project configuration.
$buildToolsDir = Join-Path $sdkDir 'build-tools\36.0.0'
if (-not (Test-Path -LiteralPath $buildToolsDir)) {
    Stop-WithMessage 'Android SDK Build-Tools 36.0.0 is missing. Install it in Android Studio > Tools > SDK Manager > SDK Tools.'
}
$env:ANDROID_HOME = $sdkDir
$env:ANDROID_SDK_ROOT = $sdkDir
Write-Host "Android SDK Platform: OK ($platformJar)" -ForegroundColor Green
Write-Host "Build Tools: OK ($buildToolsDir)" -ForegroundColor Green

$stamp = Get-Date -Format 'yyyyMMdd_HHmmss'
$runRoot = Join-Path $WorkspaceRoot "v1.4.0_validation_$stamp"
$extractRoot = Join-Path $runRoot 'extracted'
New-Item -ItemType Directory -Path $extractRoot -Force | Out-Null
Copy-Item -LiteralPath $zipPath -Destination (Join-Path $runRoot 'source-original.zip')
Expand-Archive -LiteralPath $zipPath -DestinationPath $extractRoot -Force

$appGradleCandidates = @(Get-ChildItem -LiteralPath $extractRoot -Recurse -File -Filter 'build.gradle.kts' | Where-Object { $_.FullName -match '[\\/]app[\\/]build\.gradle\.kts$' })
if ($appGradleCandidates.Count -ne 1) {
    Stop-WithMessage "Expected exactly one app/build.gradle.kts, found $($appGradleCandidates.Count)."
}
$projectRoot = Split-Path -Parent (Split-Path -Parent $appGradleCandidates[0].FullName)
$versionText = Get-Content -LiteralPath $appGradleCandidates[0].FullName -Raw
if ($versionText -notmatch 'versionName\s*=\s*"1\.4\.0"' -or
    $versionText -notmatch 'versionCode\s*=\s*7' -or
    $versionText -notmatch 'compileSdk\s*=\s*37' -or
    $versionText -notmatch 'targetSdk\s*=\s*37' -or
    $versionText -notmatch 'minSdk\s*=\s*24' -or
    $versionText -notmatch 'applicationId\s*=\s*"lk\.police\.kegallecontacts"') {
    Stop-WithMessage 'Gradle app identity / version / SDK settings do not match the expected v1.4.0 project.'
}

$wrapperProperties = Get-Content -LiteralPath (Join-Path $projectRoot 'gradle\wrapper\gradle-wrapper.properties') -Raw
if ($wrapperProperties -notmatch 'gradle-9\.3\.1-(bin|all)\.zip') {
    Stop-WithMessage 'Expected Gradle Wrapper 9.3.1 was not found in gradle/wrapper/gradle-wrapper.properties.'
}
$versionCatalog = Get-Content -LiteralPath (Join-Path $projectRoot 'gradle\libs.versions.toml') -Raw
if ($versionCatalog -notmatch '(?m)^agp\s*=\s*"9\.1\.1"') {
    Stop-WithMessage 'Expected Android Gradle Plugin 9.1.1 was not found in gradle/libs.versions.toml.'
}
Write-Host 'Project identity / version / SDK / AGP / Gradle wrapper checks: OK' -ForegroundColor Green

$debugKey = Join-Path $projectRoot 'debug.keystore'
if (-not (Test-Path -LiteralPath $debugKey)) {
    $profileDebugKey = Join-Path $env:USERPROFILE '.android\debug.keystore'
    if (Test-Path -LiteralPath $profileDebugKey) {
        Copy-Item -LiteralPath $profileDebugKey -Destination $debugKey
        Write-Host 'Copied the existing per-user DEBUG keystore into the isolated validation copy only.' -ForegroundColor Green
    }
    else {
        Stop-WithMessage 'Required debug.keystore was not found. Open Android Studio once to create your per-user DEBUG key, then rerun. Do NOT create or replace the production release keystore.'
    }
}

$gradlew = Join-Path $projectRoot 'gradlew.bat'
$testLog = Join-Path $runRoot 'unit-tests.log'
$testErr = Join-Path $runRoot 'unit-tests.stderr.log'
$buildLog = Join-Path $runRoot 'debug-build.log'
$buildErr = Join-Path $runRoot 'debug-build.stderr.log'
$cmd = $env:ComSpec
if (-not $cmd) { $cmd = 'cmd.exe' }
Push-Location $projectRoot
try {
    Write-Host '[1/2] Running unit and Robolectric tests...' -ForegroundColor Yellow
    $testArgs = '/d /s /c ""' + $gradlew + '" :app:testDebugUnitTest --no-daemon --stacktrace"'
    $testExit = Invoke-RedirectedProcess -FilePath $cmd -ArgumentLine $testArgs -WorkingDirectory $projectRoot -StdOutPath $testLog -StdErrPath $testErr
    if (Test-Path -LiteralPath $testLog) { Get-Content -LiteralPath $testLog | ForEach-Object { Write-Host $_ } }
    if (Test-Path -LiteralPath $testErr) { Get-Content -LiteralPath $testErr | ForEach-Object { Write-Host $_ -ForegroundColor DarkYellow } }
    if ($testExit -ne 0) { Stop-WithMessage "Unit tests failed with exit code $testExit. See $testLog and $testErr" }
    Write-Host 'Unit tests: PASSED' -ForegroundColor Green

    Write-Host '[2/2] Building DEBUG APK...' -ForegroundColor Yellow
    $buildArgs = '/d /s /c ""' + $gradlew + '" :app:assembleDebug --no-daemon --stacktrace"'
    $buildExit = Invoke-RedirectedProcess -FilePath $cmd -ArgumentLine $buildArgs -WorkingDirectory $projectRoot -StdOutPath $buildLog -StdErrPath $buildErr
    if (Test-Path -LiteralPath $buildLog) { Get-Content -LiteralPath $buildLog | ForEach-Object { Write-Host $_ } }
    if (Test-Path -LiteralPath $buildErr) { Get-Content -LiteralPath $buildErr | ForEach-Object { Write-Host $_ -ForegroundColor DarkYellow } }
    if ($buildExit -ne 0) { Stop-WithMessage "Debug APK build failed with exit code $buildExit. See $buildLog and $buildErr" }
}
finally {
    Pop-Location
}

$apkPath = Join-Path $projectRoot 'app\build\outputs\apk\debug\app-debug.apk'
if (-not (Test-Path -LiteralPath $apkPath)) {
    Stop-WithMessage 'Gradle reported success, but the expected Debug APK was not found.'
}
$apkHash = (Get-FileHash -LiteralPath $apkPath -Algorithm SHA256).Hash
Write-Host ''
Write-Host 'VALIDATION SUCCEEDED' -ForegroundColor Green
Write-Host "Project copy: $projectRoot"
Write-Host "Debug APK: $apkPath"
Write-Host "Debug APK SHA-256: $apkHash"
Write-Host "Test log: $testLog"
Write-Host "Build log: $buildLog"
Write-Host 'Original ZIP and existing Android project were not modified.' -ForegroundColor Cyan
Write-Host 'No GitHub push, tag, release publish, Firebase deploy, or production keystore operation was performed.' -ForegroundColor Cyan
