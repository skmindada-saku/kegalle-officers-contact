# APK Build මාර්ගෝපදේශය (APK_BUILD_GUIDE_SI.md — v1.2.1)

## 1. Build Toolchain (පරීක්ෂා කර ස්ථාපිත අනුවාද)
- **AGP:** `9.1.1` / **Gradle:** `9.3.1` / **compileSdk:** `36` / **targetSdk:** `36` / **minSdk:** `24`
- **JDK:** Java 17 (Temurin) හෝ Java 21
- **Version:** `1.2.1` (`versionCode = 5`)

## 2. Local Configuration (රහස් Git වෙත Commit නොකරන්න)
`local.properties.example` පිටපත් කර `local.properties` සාදා (හෝ `.env` සාදා) පහත අගයන් යොදන්න:
- `sdk.dir` (Windows Android SDK පථය)
- `FIREBASE_API_KEY`, `FIREBASE_APP_ID`, `FIREBASE_PROJECT_ID`
- `GITHUB_OWNER=skmindada-saku`
- `GITHUB_REPO=kegalle-officers-contact`
- `GOOGLE_WEB_CLIENT_ID=<ඔබගේ Web Client ID>`
- Release Build සඳහා `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS=kegallecontacts`, `KEY_PASSWORD`

## 3. Windows PowerShell Script මඟින් Build කිරීම
```powershell
# Debug APK
.\tools\Build-APK.ps1 -BuildType Debug

# Signed Release APK
.\tools\Build-APK.ps1 -BuildType Release
```

## 4. Gradle CLI මඟින් Build කිරීම
```bash
./gradlew :app:testDebugUnitTest --no-daemon
./gradlew :app:assembleDebug --no-daemon
./gradlew :app:assembleRelease --no-daemon
```

- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- Signed Release APK: `app/build/outputs/apk/release/app-release.apk`
- AI Studio Cloud තුළ Build කරන්නේ නම් Secrets Panel හි `FIREBASE_*`, `GITHUB_OWNER`, `GITHUB_REPO`, සහ `GOOGLE_WEB_CLIENT_ID` සකසා තිබීම ප්‍රමාණවත්ය.
