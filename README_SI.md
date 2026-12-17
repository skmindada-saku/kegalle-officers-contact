# Kegalle Police Officer's Contact App (v1.4.0)

කෑගල්ල පොලිස් කොට්ඨාසයේ නිලධාරීන්ගේ දුරකථන සම්බන්ධතා නාමාවලිය සඳහා නිර්මාණය කරන ලද ආරක්ෂිත Android යෙදුම (Jetpack Compose + Material 3 + Firebase Auth + Cloud Firestore + GitHub Live APK Update).

## v1.4.0 ප්‍රධාන නවීකරණ සහ සුරැකුණු විශේෂාංග

1. **Android 17 (API 37) සහ Android 7.0+ (API 24+) පූර්ණ සහාය:**
   - `minSdk = 24`, `compileSdk = 37`, `targetSdk = 37` (AGP `9.1.1`, Gradle `9.3.1`).
   - Orientation/resizability අගුළු නොමැති බැවින් Large Screen / Tablet / Foldable resizing සඳහා Android 17 ප්‍රමිතීන්ට අනුකූල වේ.
2. **නත්තල් සහ නව වසර 2027 උත්සව තේමාව (Christmas & New Year 2027):**
   - Christmas Red, Pine Green, Gold, Ivory, Silver, White වර්ණ සැලසුම, මෘදු හිම පතනය (Snowfall), Snowflake සැරසිලි, සහ නිල ලාංඡනය විකෘති නොකරන කුඩා Santa තොප්පි සැරසිල්ල.
   - Battery Saver හෝ Reduced Motion සක්‍රිය විට Animation ස්වයංක්‍රීයව නවතී.
   - **2027 ජනවාරි 10** දිනෙන් පසු (ජනවාරි 11 සිට) ස්වයංක්‍රීයව සාමාන්‍ය Sri Lankan Police තේමාවට මාරු වේ.
3. **නව උත්සව Launcher Icon, Android 13+ Monochrome Vector Icon සහ Splash Screen:**
   - Adaptive, Round, Vector Monochrome (`ic_launcher_monochrome.xml`), Android 12+ Splash Screen, සහ ආරක්ෂිත Normal Icon Fallback ඇතුළත්ය (activity-alias අවදානම් භාවිත නොකරයි).
4. **පිරිසිදු ප්‍රධාන තිරය සහ Live Cloud Sync Header:**
   - ප්‍රධාන තිරය සරල කරමින් `Total`, `No Phone`, `Cloud Sync` විස්තර, `Last Successful Sync`, සහ `Everything is Synced` (Server-confirmed විට පමණක්) **More** මෙනුව වෙත ගෙන ගොස් ඇත.
   - ඉහළින් ඇති සංයුක්ත `Live Cloud Sync` තීරුව සැබෑ Firestore Metadata අනුව `Connected / Synced`, `Synchronizing • Cached data`, `Pending Writes`, `Offline Mode`, හෝ `Sync Failed` සහ `Last Successful Sync` පෙන්වයි.
5. **ආරම්භයේදී බාධා නොකරන GitHub Update පරීක්ෂාව:**
   - App ආරම්භයේදී පසුබිමින් (`skmindada-saku/kegalle-officers-contact`) නවතම Release පරීක්ෂා කර Installed/Latest Version, Release Notes, `Update Now`, සහ `Not Now / Continue to App` සමඟ Dialog පෙන්වයි. Offline වුවද App එක සාමාන්‍ය පරිදි විවෘත වේ.
   - Package ID, Version Code, Release Signing Certificate (`BE2751D7...`), සහ `.sha256` Checksum සත්‍යාපනය කරයි.
6. **පෙර v1.3.0 හි සියලු විශේෂාංග සුරැකී ඇත:**
   - සිංහල (පෙරනිමි) ↔ English භාෂා මාරුව, Google Sign-In + Email Login/Verification, ADMIN/USER අවසර, Delete-නොමැති 2-field CSV Import, UID Privacy, සහ Consent-Based Registered Users නාමාවලිය.

## පද්ධති අවශ්‍යතා සහ Configuration

- Android `applicationId`: `lk.police.kegallecontacts` (`namespace = "com.example"`)
- Version: `1.4.0` (`versionCode = 7`)
- SDK: `minSdk = 24`, `compileSdk = 37`, `targetSdk = 37`
- Firebase Project ID: `kegalle-police-contacts` (`asia-south1`, Spark Plan)
- Release Certificate SHA-256: `BE2751D73D809A1B9B96678E7991CE352371EF38EB823BFF37ED5054F7A2C158`
- GitHub Repository: `https://github.com/skmindada-saku/kegalle-officers-contact`

## අත්පොත් සහ මෙවලම් (Sinhala Guides & Tools)

- `tools/Prepare-v1.4.0-Release.ps1` — ආරක්ෂිත Local Backup + Separate Working Copy + Tests/Debug APK පරීක්ෂාව (GitHub/Firebase push නොකරයි)
- `RELEASE_GUIDE_SI.md` — v1.4.0 නිල GitHub Release ප්‍රකාශන උපදෙස්
- `TEST_REPORT_SI.md` — v1.4.0 ස්වයංක්‍රීය පරීක්ෂණ (55/55) සහ Android 17 වාර්තාව
- `FIREBASE_SETUP_GUIDE_SI.md`, `USER_ACCESS_GUIDE_SI.md`, `GOOGLE_SIGNIN_SETUP_SI.md`, `ADMIN_BOOTSTRAP_GUIDE_SI.md`, `GITHUB_SETUP_GUIDE_SI.md`, `APK_BUILD_GUIDE_SI.md`, `SECURITY_AND_PRIVACY_SI.md`, `TROUBLESHOOTING_SI.md`
