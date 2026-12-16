# පරීක්ෂණ සහ තත්ත්ව සහතික වාර්තාව (Test & Verification Report — Sinhala)

**ව්‍යාපෘතිය:** Kegalle Police Officer's Contact App (`v1.2.0 (පෙර build)`, `lk.police.kegallecontacts`)  
**වාර්තා දිනය:** 2026-12-15  

---

## 1. ස්වයංක්‍රීය JVM සහ Robolectric පරීක්ෂණ (`./gradlew :app:testDebugUnitTest`)

**සමස්ත ප්‍රතිඵලය:** **PASS — 34 / 34 Tests Passed (0 Failures, 0 Errors, 0 Skipped)**

| Test Suite | පරීක්ෂණ ගණන | තත්ත්වය | ආවරණය කරන ලද පරීක්ෂණ |
|---|---|---|---|
| `AuthValidationTest` | 4 | **PASS** | ලියාපදිංචි නාමය, Email, Mobile Number, Password හා Confirm Password වලංගුකරණය |
| `ExampleRobolectricTest` | 8 | **PASS** | `lk.police.kegallecontacts` (`v1.2.0`, code `4`), `SetupRequiredScreen`, `ADMIN` vs `USER` Role UI වෙනස (USER සඳහා Add FAB / Edit / CSV සැඟවීම, Zero Delete UI), `LoginScreen` (Google Sign-In + Email + Forgot Password + Create Account), `RegisterScreen` validation, `EmailVerificationScreen`, `ProfileDialog` |
| `FirebaseConfigAndManifestTest` | 4 | **PASS** | `AppConfig` default/custom values, placeholder detection, Google Web Client ID configuration check, Manifest permissions (`INTERNET`, `REQUEST_INSTALL_PACKAGES`, `POST_NOTIFICATIONS`) |
| `GitHubUpdateTest` | 4 | **PASS** | `skmindada-saku/kegalle-officers-contact` Release JSON parsing, Semantic version comparison & downgrade protection, `.sha256` asset recognition, Invalid APK rejection |
| `OfficerContactTest` | 7 | **PASS** | Rank search, Reg.No search, Sinhala Name search, Leading-zero Mobile search, Empty mobile support, Strict 2-field `toFirestoreMap()`, Deterministic Sinhala/English IDs |
| `OfficerCsvParserTest` | 6 | **PASS** | UTF-8 BOM + Sinhala + CRLF + Quoted commas, Extra columns ignored, Missing headers error, Empty name invalidation, Duplicate deduplication, `< 500` batch splitting |
| `ExampleUnitTest` | 1 | **PASS** | Basic JUnit sanity check |

---

## 2. Firestore Security Rules Emulator පරීක්ෂණ (`firestore.test.js`)

**පරිසරය:** Local Firebase Firestore Emulator (`127.0.0.1:8085`) + `@firebase/rules-unit-testing`  
**සමස්ත ප්‍රතිඵලය:** **PASS — 9 / 9 Tests Passed (0 Failures)**

| පරීක්ෂණය | තත්ත්වය |
|---|---|
| 1. Unauthenticated සහ Anonymous පරිශීලකයන් `officers`, `userProfiles`, `adminUsers` වලින් සම්පූර්ණයෙන් අවහිර කිරීම | **PASS** |
| 2. Email verify නොකළ (`email_verified == false`) ගිණුම් වලින් `officers` හා `userProfiles` අවහිර කිරීම | **PASS** |
| 3. Verified normal `USER` (`userAccess` නොමැතිවම): `officers` read/list අවසර ඇත; create/update/delete අවහිරයි | **PASS** |
| 4. Normal `USER`: තම `userProfiles/{uid}` පමණක් create/read/update අවසර ඇත; අන් අයගේ profiles හෝ privilege fields (`role`/`isAdmin`/`admin`) ලිවීම අවහිරයි | **PASS** |
| 5. Normal `USER`: `adminUsers/{uid}` ලිවීම (Self-promotion), අන් අයගේ `adminUsers` කියවීම හා list කිරීම අවහිරයි | **PASS** |
| 6. Active `ADMIN`: තම `adminUsers/{uid}` කියවීම, `userProfiles` count කියවීම, ක්ෂේත්‍ර 2ක `officers` create/update අවසර ඇත; `officers` delete අවහිරයි | **PASS** |
| 7. Inactive හෝ non-admin `adminUsers` ලේඛන මඟින් `officers` create/update අවහිර කිරීම | **PASS** |
| 8. `officers` Strict 2-field Schema: Admin හට පවා අමතර fields, වැරදි data types, හෝ හිස් `displayName` ලිවීම ප්‍රතික්ෂේප කිරීම | **PASS** |
| 9. Real-time Admin revocation (`active=false` කළ සැණින් write access අහිමි වීම) සහ legacy `userAccess` collection සම්පූර්ණයෙන් අගුළු දැමීම | **PASS** |

---

## 3. Release APK Build සහ Security Hygiene පරීක්ෂා

| පරීක්ෂණය | තත්ත්වය | සටහන |
|---|---|---|
| Signed Release APK Build (`./gradlew :app:assembleRelease`) | **PASS** | Disposable test keystore එකක් භාවිතයෙන් `app-release.apk` (19 MB) සාර්ථකව build වී keystore ඉවත් කරන ලදී. |
| Prohibited Pattern Scan (`signInAnonymously`, `officers` client delete) | **PASS** | `app/src/main/` තුළ කිසිදු තහනම් pattern එකක් නොමැත. |
| AI Studio Preview Build (`compile_applet`) | **PASS** | අවසාන build verification සමඟ තහවුරු කර ඇත. |

---

## 4. සැබෑ Cloud / External Environment මත රඳා පවතින (මෙම Workspace හි ධාවනය නොකළ) අයිතම

පහත අයිතම සඳහා සැබෑ Firebase Console configuration, Google OAuth Web Client ID, GitHub Repository Push/Secrets, සහ Physical Device අවශ්‍ය වන බැවින් **NOT EXECUTED (පරිශීලක පියවර අවශ්‍යයි)** ලෙස සටහන් කරමු:

| අයිතමය | තත්ත්වය | හේතුව සහ කළ යුතු පියවර |
|---|---|---|
| Live Firebase Google Sign-In (`CredentialManager`) & Email Verification Flow | **NOT EXECUTED** | Firebase Console හි `Email/Password` සහ `Google` providers enable කර, SHA-1/SHA-256 + `GOOGLE_WEB_CLIENT_ID` සැකසීම අවශ්‍යයි (`GOOGLE_SIGNIN_SETUP_SI.md` බලන්න). |
| Cloud Firestore Rules Live Deploy & `adminUsers/{UID}` Bootstrap | **NOT EXECUTED** | `firestore.rules` Cloud Firestore වෙත publish කර පළමු Admin UID සඳහා `adminUsers/{UID}` (`role="admin"`, `active=true`) සෑදිය යුතුය (`ADMIN_BOOTSTRAP_GUIDE_SI.md` බලන්න). |
| GitHub Actions `v1.2.0` Release Workflow (`.github/workflows/release.yml`) | **NOT EXECUTED** | `skmindada-saku/kegalle-officers-contact` වෙත code සහ `v1.2.0` tag push කර GitHub Secrets/Variables පරීක්ෂා කළ යුතුය (`RELEASE_GUIDE_SI.md` බලන්න). |
| Physical Device Live APK Update & Signature Verification | **NOT EXECUTED** | Public GitHub Release `v1.2.0` APK asset එක නිකුත් වූ පසු සැබෑ Android දුරකථනයකින් පරීක්ෂා කළ යුතුය. |


**සටහන:** මෙම වාර්තාව මුල් v1.2.0 source build එකේ test ප්‍රතිඵලයයි. v1.2.1 සඳහා tests නැවත ධාවනය කළ යුතුය.
