# Kegalle Police Officer's Contact App (v1.2.1)

කෑගල්ල පොලිස් කොට්ඨාසයේ නිලධාරීන්ගේ දුරකථන සම්බන්ධතා නාමාවලිය සඳහා නිර්මාණය කරන ලද ආරක්ෂිත Android යෙදුම (Jetpack Compose + Firebase Auth + Cloud Firestore + GitHub Live APK Update).

## v1.2.1 ප්‍රධාන විශේෂාංග

1. **ස්වයංක්‍රීය පරිශීලක ලියාපදිංචිය (Automatic USER Access):**
   - **Continue with Google** (Jetpack Credential Manager) හෝ **Email/Password Registration** (විද්‍යුත් තැපැල් සත්‍යාපනය සහිතව) මඟින් පිවිසෙන සෑම පරිශීලකයෙකුටම `USER` ප්‍රවේශය ස්වයංක්‍රීයව ලැබේ.
   - සාමාන්‍ය පරිශීලකයින් සඳහා පැරණි `userAccess/{UID}` allowlist අනුමැතිය තවදුරටත් අවශ්‍ය නොවේ.
   - අනවසර Anonymous පිවිසීම් සම්පූර්ණයෙන්ම අවහිර කර ඇත.
2. **භූමිකා වෙන්කිරීම (USER vs ADMIN):**
   - **USER:** සම්පූර්ණ නාමාවලිය සෙවීම සහ කියවීම, Dial (`ACTION_DIAL`), SMS (`ACTION_SENDTO`), Offline Cache, තම `userProfiles/{UID}` සංස්කරණය, GitHub App Update පරීක්ෂාව.
   - **ADMIN (`adminUsers/{UID}` මඟින් Firebase Console තුළින් පමණක් පාලනය කෙරේ):** නව සම්බන්ධතා එකතු කිරීම, සංස්කරණය කිරීම, Bulk CSV Import, Admin Dashboard සාරාංශ බැලීම.
   - **Delete සම්පූර්ණයෙන්ම අක්‍රියයි:** Admin හට පවා App එකෙන් Contact Delete කළ නොහැක (`allow delete: if false`).
3. **දත්ත Schema සීමාව:**
   - `officers/{contactId}` තුළ ගබඩා වන්නේ `displayName` සහ `mobileNumber` යන Fields දෙක පමණි.
   - `userProfiles/{uid}` තුළ `displayName` සහ `mobileNumber` පමණක් ගබඩා වේ (`role`/`admin` වැනි privilege fields Firestore Rules මඟින් ප්‍රතික්ෂේප කෙරේ).
4. **Neomorphic + Azure Blue UI & 3D Adaptive Icon:**
   - Light/Dark තේමා, 3D Animated Logo, Compact Contact Rows, සහ Live GitHub APK Update System (Signature + VersionCode verification).

## පද්ධති අවශ්‍යතා සහ Configuration

- Android `applicationId`: `lk.police.kegallecontacts`
- Version: `1.2.1` (`versionCode = 5`)
- Firebase Project ID: `kegalle-police-contacts` (Location: `asia-south1`, Spark Plan)
- GitHub Repository: `https://github.com/skmindada-saku/kegalle-officers-contact`

## අත්පොත් (Sinhala Guides)

- `FIREBASE_SETUP_GUIDE_SI.md` — Firebase Auth, Firestore & Rules යෙදවීම
- `GOOGLE_SIGNIN_SETUP_SI.md` — Google Sign-In Web Client ID & SHA-1/SHA-256 සැකසීම
- `ADMIN_BOOTSTRAP_GUIDE_SI.md` — පළමු Admin සැකසීම සහ v1.1.1 ගිණුම් සංක්‍රමණය
- `GITHUB_SETUP_GUIDE_SI.md` — GitHub Repository, Secrets & Variables සැකසීම
- `UPLOAD_TO_GITHUB_SI.md` — Source Code GitHub වෙත Push කරන පියවර
- `APK_BUILD_GUIDE_SI.md` — Local/Windows Debug & Release APK Build
- `RELEASE_GUIDE_SI.md` — v1.2.1 නිල GitHub Release ප්‍රකාශනය
- `SECURITY_AND_PRIVACY_SI.md` — ආරක්ෂාව සහ Open Directory පෞද්ගලිකත්ව සටහන
- `TROUBLESHOOTING_SI.md` — ගැටළු නිරාකරණය


## APK යාවත්කාලීන කිරීම
- `UPDATE_SYSTEM_GUIDE_SI.md` — Firebase local configuration, signed APK build සහ GitHub Public Release update පියවර.
