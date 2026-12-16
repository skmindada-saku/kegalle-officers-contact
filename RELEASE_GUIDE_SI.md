# නිල GitHub Release ප්‍රකාශන මාර්ගෝපදේශය (RELEASE_GUIDE_SI.md)

## 1. පූර්ව පරීක්ෂාව (Pre-Release Checklist)
1. `app/build.gradle.kts` හි `versionName = "1.2.1"` සහ `versionCode = 5` (පෙර Release එකේ `versionCode` ට වඩා වැඩි) බව තහවුරු කරන්න.
2. `GITHUB_SETUP_GUIDE_SI.md` අනුව GitHub Secrets 7 සහ `GOOGLE_WEB_CLIENT_ID` Variable සකසා ඇති බව තහවුරු කරන්න.
3. සියලු Unit/Robolectric පරීක්ෂණ (`./gradlew :app:testDebugUnitTest`) සහ Firestore Emulator Rules පරීක්ෂණ සමත් වී ඇති බව තහවුරු කරන්න.
4. කිසිදු `.env`, `local.properties`, `*.jks`, හෝ පෞද්ගලික CSV ගොනුවක් repository තුළ නොමැති බව `git status` මඟින් පරීක්ෂා කරන්න.

## 2. Tag Push කර ස්වයංක්‍රීය Release නිර්මාණය කිරීම
`.github/workflows/release.yml` ක්‍රියාත්මක වන්නේ `v*` tag එකක් Push කළ විටය:

```bash
git tag v1.2.1
git push origin v1.2.1
```

## 3. GitHub Actions Workflow පියවර
1. Git Tag (`v1.2.1`) සහ Gradle `versionName` (`1.2.1`) ගැළපේදැයි හා `versionCode` වැඩි වී ඇත්දැයි පරීක්ෂා කරයි.
2. JDK 17 + Android SDK 36 සකසා `:app:testDebugUnitTest` ක්‍රියාත්මක කරයි.
3. Secrets භාවිතයෙන් Signed Release APK (`kegalle-police-contacts-v1.2.1.apk`) නිපදවා `apksigner verify` කරයි.
4. `sha256sum` මඟින් `kegalle-police-contacts-v1.2.1.apk.sha256` නිපදවයි.
5. තාවකාලික Keystore ගොනුව Runner වෙතින් මකා දමයි.
6. Signed APK සහ `.sha256` ගොනුව සමඟ Public GitHub Release ප්‍රකාශයට පත් කරයි (`make_latest: true`).

## 4. Public Release ආරක්ෂණ සටහන
- **වැදගත්:** GitHub Public Release එකක ඇති APK ගොනුව ඕනෑම අයෙකුට Download කළ හැකිය.
- එබැවින් App එක ඇතුළත Firebase Secrets පමණක් (Client identifiers) ඇති අතර කිසිදු Admin password, private keystore, හෝ officer CSV දත්තයක් APK තුළ අඩංගු නොවේ.
- සියලුම සම්බන්ධතා දත්ත Firebase Auth + Firestore Security Rules මඟින් ආරක්ෂා වේ.
- In-app Live Updater ගොනුව ස්ථාපනය කිරීමට පෙර **Package Name (`lk.police.kegallecontacts`)**, **Higher `versionCode`**, සහ **Matching Signing Certificate SHA-256** අනිවාර්යයෙන් සත්‍යාපනය කරයි.
