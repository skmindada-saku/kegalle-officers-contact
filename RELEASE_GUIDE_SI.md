# නිල GitHub Release ප්‍රකාශන මාර්ගෝපදේශය (RELEASE_GUIDE_SI.md — v1.4.0)

## 1. ආරක්ෂිත Local පෙර-සූදානම් පියවර (`tools/Prepare-v1.4.0-Release.ps1`)
GitHub වෙත Push කිරීමට හෝ Tag සෑදීමට පෙර, මෙම ආරක්ෂිත Script එක මඟින් වෙනම Working Copy එකක් සහ Timestamped Backup එකක් සාදා Tests + Debug APK Build පරීක්ෂා කළ හැකිය:

```powershell
# සම්පූර්ණ Local Preparation (Timestamped Backup + Separate Working Copy + 55 Tests + Debug APK)
powershell -ExecutionPolicy Bypass -File .\tools\Prepare-v1.4.0-Release.ps1

# Backup සහ Working Copy ස්ථාන වෙනස් කිරීමට අවශ්‍ය නම්:
powershell -ExecutionPolicy Bypass -File .\tools\Prepare-v1.4.0-Release.ps1 -WorkingCopyRoot "D:\Work\KegallePrep" -BackupRoot "D:\Backups\Kegalle"
```

> **ආරක්ෂණ සටහන:** `Prepare-v1.4.0-Release.ps1` කිසිවිටෙක `git push`, `git tag`, GitHub Release, Firebase Deploy, හෝ Production Keystore ජනනය සිදු නොකරයි. Local `debug.keystore` ඇත්නම් එය පමණක් ආරක්ෂිතව සුරකී.

## 2. පූර්ව පරීක්ෂාව (Pre-Release Checklist)
1. `app/build.gradle.kts` හි `versionName = "1.4.0"`, `versionCode = 7` (`v1.3.0` හි `versionCode = 6` ට වඩා වැඩි), `minSdk = 24`, `compileSdk = 37`, සහ `targetSdk = 37` බව තහවුරු කරන්න.
2. `GITHUB_SETUP_GUIDE_SI.md` අනුව GitHub Secrets (`FIREBASE_API_KEY`, `FIREBASE_APP_ID`, `FIREBASE_PROJECT_ID`, `SIGNING_KEY_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) සහ `GOOGLE_WEB_CLIENT_ID` සකසා ඇති බව තහවුරු කරන්න.
3. පැරණි උපාංග වෙත Live Update ක්‍රියා කිරීමට **පෙර v1.3.0 සඳහා භාවිත කළ එකම Release Keystore** භාවිත කරන්න (`SHA-256: BE2751D73D809A1B9B96678E7991CE352371EF38EB823BFF37ED5054F7A2C158`). **නව Keystore එකක් සාදන්න එපා.**
4. කිසිදු `.env`, `local.properties`, `*.jks`, `google-services.json`, හෝ පෞද්ගලික CSV ගොනුවක් repository තුළ නොමැති බව `git status` මඟින් පරීක්ෂා කරන්න.

## 3. Windows PowerShell මඟින් අතින් Commit & v1.4.0 Tag Push කිරීම (ඔබ සූදානම් වූ විට පමණක්)

```powershell
# 1. Status සහ Tests පරීක්ෂා කරන්න
git status
.\gradlew.bat :app:testDebugUnitTest --no-daemon

# 2. වෙනස්කම් main branch වෙත Commit & Push කරන්න
git add .
git commit -m "Release v1.4.0: Android 17 (API 37), Christmas/New Year 2027 theme, Live Cloud Sync header & non-blocking startup updater"
git push origin main

# 3. v1.4.0 Tag නිර්මාණය කර GitHub Actions Release ආරම්භ කරන්න
git tag v1.4.0
git push origin v1.4.0
```

## 4. GitHub Actions Workflow පියවර (`.github/workflows/release.yml`)
`v1.4.0` tag එක Push කළ පසු ස්වයංක්‍රීයව:
1. Git Tag (`v1.4.0`) සහ Gradle `versionName` (`1.4.0`) ගැළපේදැයි හා `versionCode` (`7 > 6`) වැඩි වී ඇත්දැයි පරීක්ෂා කරයි.
2. JDK 21 + Android SDK 37 (`platforms;android-37`, `build-tools;37.0.0`) සකසා `:app:testDebugUnitTest` පරීක්ෂණ 55ම ක්‍රියාත්මක කරයි.
3. Secrets භාවිතයෙන් Signed Release APK (`kegalle-police-contacts-v1.4.0.apk`) නිපදවා `apksigner verify` මඟින් `BE2751D7...` Certificate SHA-256 තහවුරු කරයි.
4. `sha256sum` මඟින් `kegalle-police-contacts-v1.4.0.apk.sha256` නිපදවයි.
5. තාවකාලික Keystore ගොනුව Runner වෙතින් මකා දමයි.
6. Signed APK සහ `.sha256` Checksum ගොනුව සමඟ Public GitHub Release ප්‍රකාශයට පත් කරයි (`make_latest: true`).
