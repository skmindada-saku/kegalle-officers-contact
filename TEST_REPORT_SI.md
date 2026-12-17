# පරීක්ෂණ සහ තත්ත්ව සහතික වාර්තාව (Test & Verification Report — Sinhala, v1.4.0)

**ව්‍යාපෘතිය:** Kegalle Police Officer's Contact App (`v1.4.0`, `versionCode = 7`, `lk.police.kegallecontacts`)
**SDK සහ Build Tooling:** `minSdk = 24` (Android 7.0+) • `compileSdk = 37` • `targetSdk = 37` (Android 17) • AGP `9.1.1` • Gradle `9.3.1`
**වාර්තා දිනය:** 2026-12-16

---

## 1. ස්වයංක්‍රීය JVM සහ Robolectric පරීක්ෂණ (`./gradlew :app:testDebugUnitTest --no-daemon`)

**සමස්ත ප්‍රතිඵලය:** **PASS — 55 / 55 Tests Passed (0 Failures, 0 Errors, 0 Skipped)**
**Robolectric Runtime SDK:** `@Config(sdk = [36])` (Robolectric 4.16.1 තුළ සහාය දක්වන ඉහළම පරීක්ෂණ SDK අනුවාදය; Manifest `targetSdkVersion = 37` සහ `minSdkVersion = 24` තහවුරු කරන ලදී)

| Test Suite | පරීක්ෂණ ගණන | තත්ත්වය | ආවරණය කරන ලද v1.4.0 සහ මූලික පරීක්ෂණ |
|---|---|---|---|
| `V14FeaturesTest` | **9** | **PASS (9/9)** | 1) `SeasonalThemePolicy` දින සීමා (2026 දෙසැම්බර් – 2027 ජනවාරි 10 සක්‍රිය; ජනවාරි 11+ ස්වයංක්‍රියව අක්‍රිය), 2) Battery Saver (`PowerManager`) සහ Reduced Motion (`ANIMATOR_DURATION_SCALE = 0`) විට Festive Animation නැවැත්වීම, 3) `FestiveSnowfallOverlay` animated/static/off-season තත්ත්ව, 4) `resolveCloudSyncStatus` (Cached/Offline/Pending/Error කිසිවිටෙක `SYNCED` නොවීම), 5) Main Screen හි පැරණි Summary Cards ඉවත් කර More Menu වෙත ගෙන යාම සහ Cache මත `"Everything is Synced"` නොපෙන්වීම, 6) `LiveCloudSyncHeader` හි `Connected / Synced`, `Offline`, `Sync Failed` සහ `Last Successful Sync` ප්‍රදර්ශනය, 7) Startup `UpdateDialog` (Installed/Latest Version, Release Notes, `Update Now`, `Not Now / Continue to App` dismiss), 8) Seasonal Adaptive + Monochrome Vector + Standard Fallback Icon සම්පත්, 9) Off-season විට `Festive2027GreetingPill` සැඟවීම |
| `ExampleRobolectricTest` | **10** | **PASS (10/10)** | `v1.4.0` (`versionCode = 7`, `lk.police.kegallecontacts`), `SetupRequiredScreen`, `ADMIN` vs `USER` UI, Delete UI නොමැති වීම, `ProfileDialog` (සාමාන්‍ය `USER` සඳහා UID සැඟවීම / `ADMIN` සඳහා UID පෙන්වීම / `directoryConsent` OFF පෙරනිමිය), `RegisteredUsersScreen`, `LoginScreen`, `RegisterScreen`, `EmailVerificationScreen` |
| `GitHubUpdateTest` | **7** | **PASS (7/7)** | GitHub Release JSON & `.sha256` asset parsing, Semantic version සංසන්දනය, SHA-256 checksum verification/rejection, Package ID / Version Code Downgrade / Signing Certificate mismatch ප්‍රතික්ෂේප කිරීම, `UpdatePromptPolicy` throttling & deduplication |
| `OfficerContactTest` | **7** | **PASS (7/7)** | Rank/Reg.No/සිංහල නම/Mobile සෙවුම, හිස් දුරකථන අංක, Strict 2-field `toFirestoreMap()`, Deterministic document IDs |
| `AuthValidationTest` | **6** | **PASS (6/6)** | Name/Email/Mobile/Password වලංගුකරණය, `AuthSessionPolicy` (Google Sign-In verification loop නොවීම), `directoryConsent = false` පෙරනිමිය |
| `OfficerCsvParserTest` | **6** | **PASS (6/6)** | UTF-8 BOM + Sinhala + CRLF, Extra columns ignore කිරීම, Missing headers error, Duplicate deduplication, `< 500` batch splitting |
| `FirebaseConfigAndManifestTest` | **4** | **PASS (4/4)** | `lk.police.kegallecontacts`, `v1.4.0`, `versionCode = 7`, `targetSdkVersion = 37`, `minSdkVersion = 24`, Firebase initialization safety, Synthetic CSV 2-field pipeline |
| `LanguageLocalizationTest` | **3** | **PASS (3/3)** | සිංහල පෙරනිමිය, `SharedPreferences` සුරැකීම, `values/strings.xml` හා `values-en/strings.xml` සියලුම v1.4.0 strings ඇතුළුව 100% පැවතීම හා පරිවර්තනය, Runtime භාෂා මාරුව |
| `UserDirectoryTest` | **2** | **PASS (2/2)** | `PublicDirectoryUser` තුළ `displayName` + `mobileNumber` පමණක් තිබීම, සෙවුම් ගැළපීම |
| `ExampleUnitTest` | **1** | **PASS (1/1)** | JUnit මූලික පරීක්ෂණය |

---

## 2. APK Build සහ Android 17 (API 37) ගැළපුම් පරීක්ෂා

| පරීක්ෂණය | තත්ත්වය | සත්‍ය සටහන |
|---|---|---|
| `compile_applet` (Gradle Build Verification) | **PASS** | `compileSdk = 37`, `targetSdk = 37`, `minSdk = 24` යටතේ සාර්ථකව compile විය (`Build succeeded - the applet is compiled`). |
| Debug APK Build (`./gradlew :app:assembleDebug --no-daemon`) | **PASS** | API 37 target යටතේ `BUILD SUCCESSFUL` — `app-debug.apk` සාර්ථකව නිපදවන ලදී. |
| Android 17 (API 37) Behavior Review | **VERIFIED IN SOURCE** | 1) Orientation/aspect-ratio/resizability lock නොමැති බැවින් large-screen (`sw >= 600dp`) resizing සම්පූර්ණයෙන් සහාය දක්වයි; 2) APK installer `Intent` සඳහා `FileProvider` + `FLAG_GRANT_READ_URI_PERMISSION` භාවිත කරයි; 3) `REQUEST_INSTALL_PACKAGES` හා `ACTION_MANAGE_UNKNOWN_APP_SOURCES` API-safe ලෙස පරීක්ෂා කරයි; 4) `usesCleartextTraffic`, native `System.load()`, `READ_SMS`, `ContactsContract` queries, හෝ LAN discovery භාවිත නොකරයි. |
| Release CI Workflow (`.github/workflows/release.yml`) | **UPDATED** | `platforms;android-37` සහ `build-tools;37.0.0` ස්ථාපනය කිරීමට යාවත්කාලීන කර ඇත; Signing certificate SHA-256 verification සහ Secrets handling නොවෙනස්ව තබා ඇත. |
| Clean Source Hygiene | **VERIFIED** | `tools/Build-APK.ps1.before-powershell-fix.bak` ඉවත් කර ඇත; `.env`, `local.properties`, `*.jks`, `*.keystore`, `google-services.json`, `.aistudio`, `.build-outputs` clean ZIP තුළ නොමැත. |

---

## 3. මෙම Workspace තුළ ධාවනය නොකළ / පරීක්ෂා නොකළ අයිතම (Limitations & Not Executed)

| අයිතමය | තත්ත්වය | හේතුව / කළ යුතු පියවර |
|---|---|---|
| Firebase Firestore Rules Emulator (`firestore.test.js`) for v1.4.0 | **NOT EXECUTED (in v1.4.0 check)** | මෙම වටයේදී `firestore.rules` වෙනස් නොකළ නමුත් v1.4.0 සඳහා Emulator පරීක්ෂණ නැවත ධාවනය කර නොමැත (පෙර v1.3.0 හි 13/13 සමත් විය). |
| සැබෑ Android 17 (API 37) හෝ Android 7.0+ උපාංග/Emulator Runtime | **NOT EXECUTED** | Container පරිසරය තුළ Android Emulator හෝ `adb` නොමැති බැවින් Android 17 device මත live UI, snowfall battery-saver runtime, සහ APK `PackageInstaller` ප්‍රවාහය භෞතික උපාංගයක පරීක්ෂා කළ යුතුය. |
| Signed Release APK Build (`:app:assembleRelease`) | **NOT EXECUTED** | Production Release Keystore (`.jks`) සහ Release Passwords මෙම පරිසරය තුළ තබා නොමැති බැවින් GitHub Actions CI හෝ ආරක්ෂිත Local Release පරිසරයේ build කළ යුතුය. |
| Live Firebase Auth/Firestore Sync & Live GitHub v1.4.0 Release | **NOT EXECUTED** | Production Firebase දත්ත, Firebase Rules deploy, සහ GitHub tag/push කිසිවක් සිදු කර නොමැත. |
