# පරීක්ෂණ සහ තත්ත්ව සහතික වාර්තාව (Test & Verification Report — Sinhala, v1.3.0)

**ව්‍යාපෘතිය:** Kegalle Police Officer's Contact App (`v1.3.0`, `versionCode = 6`, `lk.police.kegallecontacts`)
**වාර්තා දිනය:** 2026-12-16

---

## 1. ස්වයංක්‍රීය JVM සහ Robolectric පරීක්ෂණ (`./gradlew :app:testDebugUnitTest --no-daemon`)

**සමස්ත ප්‍රතිඵලය:** **PASS — 46 / 46 Tests Passed (0 Failures, 0 Errors, 0 Skipped)**

| Test Suite | පරීක්ෂණ ගණන | තත්ත්වය | ආවරණය කරන ලද පරීක්ෂණ |
|---|---|---|---|
| `AuthValidationTest` | 6 | **PASS** | ලියාපදිංචි නාමය, Email, Mobile Number, Password වලංගුකරණය, `AuthSessionPolicy` (Google Sign-In කිසිවිටෙක Email Verification Loop වෙත නොයෑම, සත්‍යාපිත Email කෙලින්ම පිවිසීම), `directoryConsent = false` පෙරනිමිය |
| `ExampleRobolectricTest` | 10 | **PASS** | `lk.police.kegallecontacts` (`v1.3.0`, code `6`), `SetupRequiredScreen`, `ADMIN` vs `USER` UI, `ProfileDialog` තුළ සාමාන්‍ය `USER` සඳහා Firebase UID සැඟවීම (`admin_reference_uid` නොපෙන්වීම), `ADMIN` සඳහා UID පෙන්වීම, `directoryConsent` පෙරනිමි OFF switch, `RegisteredUsersScreen`, `LoginScreen` භාෂා බොත්තම, `RegisterScreen`, `EmailVerificationScreen` |
| `LanguageLocalizationTest` | 3 | **PASS** | සිංහල (`si`) පෙරනිමිය, `SharedPreferences` භාෂා සුරැකීම, `values/strings.xml` හා `values-en/strings.xml` සියලුම යතුරු 1:1 ගැළපීම, App Restart නොකර Compose UI භාෂාව ක්ෂණිකව මාරු වීම |
| `UserDirectoryTest` | 2 | **PASS** | `PublicDirectoryUser` තුළ UID/Email/Password නොමැති වීම සහ `displayName` + `mobileNumber` පමණක් තිබීම, නම සහ දුරකථන අංක සෙවුම් ගැළපීම |
| `FirebaseConfigAndManifestTest` | 4 | **PASS** | `AppConfig` (`v1.3.0`, `versionCode = 6`, `skmindada-saku/kegalle-officers-contact`), Firebase placeholder/options check, Manifest permissions, Synthetic 2-field CSV pipeline |
| `GitHubUpdateTest` | 7 | **PASS** | GitHub Release JSON & `.sha256` asset parsing, Semantic version සංසන්දනය, SHA-256 Digest සත්‍යාපනය/අවහිර කිරීම, Wrong Package/Downgrade/Signing Key Mismatch ප්‍රතික්ෂේප කිරීම, `UpdatePromptPolicy` (Cooldown + Session deduplication) |
| `OfficerContactTest` | 7 | **PASS** | Rank/Reg.No/Sinhala Name/Mobile සෙවුම, හිස් අංක සහාය, Strict 2-field `toFirestoreMap()`, Deterministic IDs |
| `OfficerCsvParserTest` | 6 | **PASS** | UTF-8 BOM + Sinhala + CRLF, Extra columns ignore කිරීම, Missing headers error, Duplicate deduplication, `< 500` batch splitting |
| `ExampleUnitTest` | 1 | **PASS** | Basic JUnit sanity check |

---

## 2. Firestore Security Rules Emulator පරීක්ෂණ (`firestore.test.js`)

**පරිසරය:** Local Firebase Firestore Emulator (`127.0.0.1:8085`) + `@firebase/rules-unit-testing`
**සමස්ත ප්‍රතිඵලය:** **PASS — 13 / 13 Tests Passed (0 Failures)**

| පරීක්ෂණය | තත්ත්වය |
|---|---|
| 1–9. Unauthenticated/Anonymous අවහිරය, Unverified Email අවහිරය, Verified USER read-only access, Own `userProfiles` access, Anti self-promotion (`adminUsers`), Active ADMIN 2-field writes, Real-time Admin revocation, Legacy `userAccess` lockdown | **PASS (9/9)** |
| 10. Public User Directory: Consent OFF විට `publicUserDirectory` ලිවීම අවහිර කිරීම; Consent ON විට `WriteBatch` මඟින් `publicUserDirectory` + `userDirectoryOwners` පරමාණුකව සෑදීම | **PASS** |
| 11. Public User Directory: Document ID ලෙස Firebase UID භාවිත කිරීම අවහිර කිරීම සහ `email`/`uid`/extra fields ප්‍රතික්ෂේප කිරීම | **PASS** |
| 12. Public User Directory: වෙනත් පරිශීලකයෙකුගේ Public Entry හෝ Ownership සංස්කරණය/මකාදැමීම සම්පූර්ණයෙන් අවහිර කිරීම | **PASS** |
| 13. Public User Directory: හිමිකරු හට `createdAt` ආරක්ෂා කරමින් `displayName`/`mobileNumber` යාවත්කාලීන කිරීමට හා Consent ඉවත් කළ විට Delete කිරීමට අවසර දීම | **PASS** |

---

## 3. APK Build සහ Security Hygiene පරීක්ෂා

| පරීක්ෂණය | තත්ත්වය | සටහන |
|---|---|---|
| Debug APK Build (`./gradlew :app:assembleDebug --no-daemon`) | **PASS** | සාර්ථකව build විය (`BUILD SUCCESSFUL`). |
| Signed Release APK Build (`./gradlew :app:assembleRelease --no-daemon`) | **PASS** | තාවකාලික `/tmp` test keystore එකක් භාවිතයෙන් `app-release.apk` (19 MB) build වී keystore වහාම ඉවත් කරන ලදී. |
| Sinhala/English UI & Hardcoded String Scan | **PASS** | UI සහ Repository ගොනු වල Hardcoded සිංහල වදන් නොමැත; `values/strings.xml` සහ `values-en/strings.xml` යතුරු 100% සමානයි. |
| Prohibited Pattern Scan (`signInAnonymously`, normal-USER UID exposure) | **PASS** | `signInAnonymously` භාවිතයක් නොමැති අතර UID පෙන්වන්නේ `ADMIN` හට පමණි. |
| AI Studio Preview Build (`compile_applet`) | **PASS** | අවසාන build verification මඟින් තහවුරු කරන ලදී. |

---

## 4. සැබෑ Cloud / External Environment මත රඳා පවතින (මෙම Workspace හි ධාවනය නොකළ) අයිතම

| අයිතමය | තත්ත්වය | කළ යුතු පියවර |
|---|---|---|
| Cloud Firestore Rules (`v1.3.0`) Live Deploy | **NOT EXECUTED** | `firestore.rules` ගොනුව Firebase Console -> Firestore -> Rules වෙත Publish කරන්න (`FIREBASE_SETUP_GUIDE_SI.md`). |
| Live Firebase Google Sign-In & Email Verification on Physical Device | **NOT EXECUTED** | සැබෑ Android උපාංගයක සිංහල ↔ English මාරුව, Google Sign-In, Email Verification Loop-Free පිවිසුම, සහ Opt-In Directory Toggle පරීක්ෂා කරන්න. |
| GitHub Actions `v1.3.0` Release Workflow (`.github/workflows/release.yml`) | **NOT EXECUTED** | `RELEASE_GUIDE_SI.md` අනුව code සහ `v1.3.0` tag push කර GitHub Release APK සහ `.sha256` නිපදවීම තහවුරු කරන්න. |
| v1.2.1 -> v1.3.0 Live Update (Same Signing Certificate Verification) | **NOT EXECUTED** | v1.2.1 ස්ථාපිත දුරකථනයක v1.3.0 GitHub Public Release මඟින් Live Update පරීක්ෂා කරන්න. |
