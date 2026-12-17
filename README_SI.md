# Kegalle Police Officer's Contact App (v1.4.0 Update Candidate)

කෑගල්ල පොලිස් කොට්ඨාසයේ නිලධාරීන්ගේ දුරකථන සම්බන්ධතා නාමාවලිය සඳහා නිර්මාණය කරන ලද ආරක්ෂිත Android යෙදුම (Jetpack Compose + Firebase Auth + Cloud Firestore + GitHub Live APK Update).

## v1.4.0 නත්තල් සහ 2027 නව අවුරුදු Update එක

- Version: `1.4.0` (`versionCode = 7`) — **තවම නිල වශයෙන් නිකුත් කර නැත**.
- Android: `minSdk = 24`, `compileSdk = 37`, `targetSdk = 37` (Android 17 API).
- Seasonal Christmas / New Year 2027 theme, මෘදු snowfall සහ reduced-motion / battery-saver සලකා බලන animation.
- Seasonal adaptive, round සහ monochrome launcher resources සහ splash screen.
- Total, No Phone සහ sync සංඛ්‍යාලේඛන More මෙනුවට ගෙනයාම.
- Firestore cache, pending writes සහ server-confirmed sync වෙන්කර පෙන්වන Live Cloud Sync header.
- ආරම්භයේදී non-blocking GitHub update check; Update Now සහ Not Now / Continue to App තේරීම්.

මෙය Source Update Candidate එකක් පමණි. Windows Gradle Build, API 37 පරීක්ෂණ සහ සැබෑ දුරකථන පරීක්ෂණ අවසන් වනතුරු Release එකක් ලෙස බෙදා නොහරින්න.

## v1.3.0 ප්‍රධාන විශේෂාංග

1. **සම්පූර්ණ සිංහල (පෙරනිමි) සහ English භාෂා සහාය:**
   - පරිශීලකයාට Login Screen හි ඉහළ තීරුවෙන්, Directory More Menu එකෙන්, හෝ මගේ පැතිකඩ (Profile Settings) තුළින් ඕනෑම වේලාවක **සිංහල ↔ English** මාරු කළ හැකිය.
   - තෝරාගත් භාෂාව `SharedPreferences` හි සුරැකෙන අතර App එක වසා නැවත විවෘත කළද මතක තබා ගනී. UI ක්ෂණිකව යාවත්කාලීන වේ (නැවත ස්ථාපනය අවශ්‍ය නොවේ).
   - පොලිස් නිලධාරීන්ගේ නම්, නිලයන්, රෙජිස්ටර් අංක, සහ දුරකථන අංක පරිවර්තනය නොකර මුල් ආකාරයෙන්ම තබා ගනී.
2. **ස්ථාවර Google & Email පිවිසුම (Verification Loop Fix):**
   - **Google Sign-In** ගිණුම් කිසිවිටෙකත් Email Verification Pending පිටුවට යොමු නොවේ.
   - සත්‍යාපිත Email/Password ගිණුම් කෙලින්ම නාමාවලියට පිවිසේ (`reload()` + `getIdToken(true)` refresh සහිතව).
   - සැසි Listener සහ Credential State ගිණුම් මාරු කිරීමේදී සම්පූර්ණයෙන් පිරිසිදු කෙරේ.
3. **සාමාන්‍ය පරිශීලකයින්ගෙන් Firebase UID සැඟවීම:**
   - සාමාන්‍ය `USER` ගිණුම් සඳහා Firebase UID හෝ Copy UID බොත්තම පෙන්වන්නේ නැත. `Admin Reference` UID ප්‍රදර්ශනය වන්නේ `ADMIN` භූමිකාවට පමණි.
4. **කැමැත්ත මත පදනම් වූ ලියාපදිංචි පරිශීලක නාමාවලිය (Registered Users):**
   - නව **පරිශීලකයින් (Users)** පිටුව හරහා තම නම සහ ජංගම දුරකථන අංකය පෙන්වීමට පැතිකඩෙන් පැහැදිලිව කැමැත්ත (`OFF` by default) ලබා දුන් සත්‍යාපිත පරිශීලකයින් පමණක් සෙවීමට සහ ඇමතීමට (`ACTION_DIAL`) හැකිය.
   - පොදු නාමාවලි ලේඛන (`publicUserDirectory/{randomDocId}`) තුළ ගබඩා වන්නේ `displayName` සහ `mobileNumber` පමණි (UID, Email, Password කිසිවක් නැත).
5. **වැඩිදියුණු කළ ස්වයංක්‍රීය GitHub APK යාවත්කාලීන පද්ධතිය:**
   - App ආරම්භයේදී, අන්තර්ජාලය නැවත සම්බන්ධ වූ විට, සහ Resume විට (තත්පර 60 Cooldown සහිතව) GitHub Releases පරීක්ෂා කරයි.
   - ස්ථාපනයට පෙර Package Name (`lk.police.kegallecontacts`), ඉහළ `versionCode`, Matching Release Signing Certificate (SHA-256), සහ `.sha256` Checksum ගොනුව සත්‍යාපනය කරයි.

## පද්ධති අවශ්‍යතා සහ Configuration

- Android `applicationId`: `lk.police.kegallecontacts` (`namespace = "com.example"`)
- Version: `1.4.0` (`versionCode = 7`)
- Firebase Project ID: `kegalle-police-contacts` (Location: `asia-south1`, Spark Plan)
- Release Certificate SHA-256: `BE2751D73D809A1B9B96678E7991CE352371EF38EB823BFF37ED5054F7A2C158`
- GitHub Repository: `https://github.com/skmindada-saku/kegalle-officers-contact`

## අත්පොත් (Sinhala Guides)

- `FIREBASE_SETUP_GUIDE_SI.md` — Firebase Auth, Firestore & v1.3.0 Security Rules යෙදවීම
- `USER_ACCESS_GUIDE_SI.md` — USER/ADMIN භූමිකා, Email Verification & Consent Directory පැහැදිලි කිරීම
- `GOOGLE_SIGNIN_SETUP_SI.md` — Google Sign-In Web Client ID & SHA-1/SHA-256 සැකසීම
- `ADMIN_BOOTSTRAP_GUIDE_SI.md` — Admin සැකසීම සහ පැරණි ගිණුම් සංක්‍රමණය
- `GITHUB_SETUP_GUIDE_SI.md` — GitHub Repository, Secrets & Variables සැකසීම
- `UPLOAD_TO_GITHUB_SI.md` — Source Code GitHub වෙත Push කරන පියවර
- `APK_BUILD_GUIDE_SI.md` — Local/Windows Debug & Release APK Build
- `RELEASE_GUIDE_SI.md` — v1.4.0 පූර්ව-නිකුතු ආරක්ෂක පරීක්ෂාව (PowerShell commands ඇතුළත්)
- `SECURITY_AND_PRIVACY_SI.md` — ආරක්ෂාව, UID Privacy සහ Consent-Based Directory පෞද්ගලිකත්ව සටහන
- `TEST_REPORT_SI.md` — Automated Tests සහ Build සත්‍යාපන වාර්තාව
- `TROUBLESHOOTING_SI.md` — ගැටළු නිරාකරණය
