# WARNING: This script commits changes, pushes the main branch, creates a version tag, and pushes that tag to GitHub.
# Do NOT run during local validation. Run only after device tests, signature checks, and explicit user approval.

[CmdletBinding()]
param()
$ErrorActionPreference = 'Stop'
$ProjectRoot = Split-Path -Parent $PSScriptRoot
Set-Location -LiteralPath $ProjectRoot

$remote = 'https://github.com/skmindada-saku/kegalle-officers-contact.git'
$versionFile = Join-Path $ProjectRoot 'app\build.gradle.kts'
$gradleText = Get-Content -LiteralPath $versionFile -Raw
$versionMatch = [regex]::Match($gradleText, 'versionName\s*=\s*"([0-9]+\.[0-9]+\.[0-9]+)"')
$codeMatch = [regex]::Match($gradleText, 'versionCode\s*=\s*([0-9]+)')
if (-not $versionMatch.Success -or -not $codeMatch.Success) { throw 'Could not read versionName/versionCode from app/build.gradle.kts.' }
$version = $versionMatch.Groups[1].Value
$tag = "v$version"
Write-Host "Preparing public source upload and release tag $tag" -ForegroundColor Cyan

if (-not (Get-Command git -ErrorAction SilentlyContinue)) { throw 'Git for Windows is not installed.' }
if (-not (Test-Path (Join-Path $ProjectRoot '.git'))) { git init | Out-Host }
$currentRemote = git remote get-url origin 2>$null
if (-not $currentRemote) { git remote add origin $remote }
elseif ($currentRemote.Trim() -ne $remote) { throw "Unexpected origin URL: $currentRemote" }

# Ensure credentials and private files cannot be committed.
$ignoredChecks = @('.env','local.properties','debug.keystore','app/google-services.json','D:/Secure/KegallePoliceContacts/kegalle-release.jks')
foreach ($item in $ignoredChecks) {
    if ($item -like 'D:*') { continue }
    git check-ignore $item *> $null
    if ($LASTEXITCODE -ne 0) { throw "Security check failed: $item is not ignored by .gitignore." }
}
$pendingPaths = @(git status --porcelain --untracked-files=all | ForEach-Object {
    if ($_.Length -ge 4) { $_.Substring(3).Trim('"') }
})
$forbidden = @($pendingPaths | Where-Object {
    $path = $_ -replace '\\', '/'
    $leaf = [System.IO.Path]::GetFileName($path)
    ($leaf -eq '.env') -or
    (($leaf -like '.env.*') -and ($leaf -ne '.env.example')) -or
    ($leaf -eq 'local.properties') -or
    ($leaf -eq 'google-services.json') -or
    ($leaf -match '\.(jks|keystore|p12|pfx|pem|key)$') -or
    ($leaf -match 'service-account.*\.json$')
})
if ($forbidden) { throw 'Potential private configuration/keystore file appears in Git status. Stop and fix .gitignore.' }

$changes = git status --porcelain
if ($changes) {
    git add -A
    if ($LASTEXITCODE -ne 0) { throw 'git add failed.' }
    git commit -m "Prepare Kegalle Contacts v$version release"
    if ($LASTEXITCODE -ne 0) { throw 'git commit failed. Configure Git author identity if requested.' }
}

$existingTag = git tag --list $tag
if ($existingTag) { throw "Tag $tag already exists locally. Do not overwrite a published release tag." }
$branch = git branch --show-current
if (-not $branch) { throw 'No current Git branch is available after commit.' }
git branch -M main
if ($LASTEXITCODE -ne 0) { throw 'Could not set the publishing branch to main.' }
$branch = 'main'
git push -u origin $branch
if ($LASTEXITCODE -ne 0) { throw 'Source push failed. Check GitHub sign-in/permissions.' }
git tag -a $tag -m "Kegalle Police Contacts $tag"
if ($LASTEXITCODE -ne 0) { throw 'Could not create release tag.' }
git push origin $tag
if ($LASTEXITCODE -ne 0) { throw 'Tag push failed.' }
Write-Host "Source uploaded. GitHub Actions should now build and publish $tag." -ForegroundColor Green
Write-Host 'Check: https://github.com/skmindada-saku/kegalle-officers-contact/actions' -ForegroundColor Cyan
Write-Host 'Release page: https://github.com/skmindada-saku/kegalle-officers-contact/releases' -ForegroundColor Cyan
