# නිල GitHub Release ප්‍රකාශන මාර්ගෝපදේශය (RELEASE_GUIDE_SI.md — v1.3.0)

## 1. පූර්ව පරීක්ෂාව (Pre-Release Checklist)
1. `app/build.gradle.kts` හි `versionName = "1.3.0"` සහ `versionCode = 6` (`v1.2.1` හි `versionCode = 5` ට වඩා වැඩි) බව තහවුරු කරන්න.
2. `GITHUB_SETUP_GUIDE_SI.md` අනුව GitHub Secrets (`FIREBASE_API_KEY`, `FIREBASE_APP_ID`, `FIREBASE_PROJECT_ID`, `SIGNING_KEY_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) සහ `GOOGLE_WEB_CLIENT_ID` සකසා ඇති බව තහවුරු කරන්න.
3. පැරණි ගිණුම් හා උපාංග සඳහා Live Update ක්‍රියා කිරීමට **පෙර v1.2.1 සඳහා භාවිත කළ එකම Release Keystore** භාවිත කරන්න (`SHA-256: BE2751D73D809A1B9B96678E7991CE352371EF38EB823BFF37ED5054F7A2C158`). **නව Keystore එකක් සාදන්න එපා.**
4. නව `firestore.rules` ගොනුව Firebase Console හෝ CLI මඟින් Publish කරන්න.
5. කිසිදු `.env`, `local.properties`, `*.jks`, හෝ පෞද්ගලික CSV ගොනුවක් repository තුළ නොමැති බව `git status` මඟින් පරීක්ෂා කරන්න.

## 2. Windows PowerShell මඟින් Code Upload, Build & v1.3.0 Tag Push කිරීම

```powershell
# 1. Source ZIP Extract කළ folder එකට පිවිස තත්ත්වය පරීක්ෂා කරන්න
git status

# 2. Tests සහ Release Build පරීක්ෂා කිරීම (විකල්ප Local Build)
.\gradlew.bat :app:testDebugUnitTest --no-daemon

# 3. වෙනස්කම් main branch වෙත Commit & Push කරන්න
git add .
git commit -m "Release v1.3.0: Sinhala/English localization, auth loop fix, consent directory & hardened auto-updater"
git push origin main

# 4. v1.3.0 Tag නිර්මාණය කර GitHub Actions Release ආරම්භ කරන්න
git tag v1.3.0
git push origin v1.3.0
```

## 3. GitHub Actions Workflow පියවර (`.github/workflows/release.yml`)
`v1.3.0` tag එක Push කළ පසු ස්වයංක්‍රීයව:
1. Git Tag (`v1.3.0`) සහ Gradle `versionName` (`1.3.0`) ගැළපේදැයි හා `versionCode` (`6 > 5`) වැඩි වී ඇත්දැයි පරීක්ෂා කරයි.
2. JDK 17 + Android SDK 36 සකසා `:app:testDebugUnitTest` සියලු Unit සහ Robolectric පරීක්ෂණ ක්‍රියාත්මක කරයි.
3. Secrets භාවිතයෙන් Signed Release APK (`kegalle-police-contacts-v1.3.0.apk`) නිපදවා `apksigner verify` කරයි.
4. `sha256sum` මඟින් `kegalle-police-contacts-v1.3.0.apk.sha256` නිපදවයි.
5. තාවකාලික Keystore ගොනුව Runner වෙතින් මකා දමයි.
6. Signed APK සහ `.sha256` Checksum ගොනුව සමඟ Public GitHub Release ප්‍රකාශයට පත් කරයි (`make_latest: true`).

## 4. Public Release ආරක්ෂණ සටහන
- **වැදගත්:** GitHub Public Release එකක ඇති APK ගොනුව ඕනෑම අයෙකුට Download කළ හැකිය. එබැවින් කිසිදු Admin password, private keystore, හෝ officer CSV දත්තයක් APK තුළ අඩංගු නොවේ.
- v1.2.1 උපාංග වෙත Auto Update ලබා දෙන විට App එක **Package Name (`lk.police.kegallecontacts`)**, **Higher `versionCode` (`6 > 5`)**, **Signing Certificate SHA-256**, සහ **APK `.sha256` Checksum** අනිවාර්යයෙන් සත්‍යාපනය කරයි.
