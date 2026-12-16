# ආරක්ෂාව සහ පෞද්ගලිකත්ව සටහන (SECURITY_AND_PRIVACY_SI.md — v1.3.0)

## 1. Open Directory පෞද්ගලිකත්ව සටහන
- v1.2.x හා v1.3.0 ප්‍රතිපත්තිය අනුව Google Sign-In හෝ සත්‍යාපිත Email/Password මඟින් පිවිසෙන **සෑම සාමාන්‍ය පරිශීලකයෙකුටම (`USER`)** `officers` නාමාවලිය කියවීමේ ප්‍රවේශය හිමිවේ (`isVerifiedUser()`).
- එබැවින් ගිණුමක් සාදා Email verify කරන හෝ Google Sign-In කරන ඕනෑම අයෙකුට `officers` හි ඇති `displayName` සහ `mobileNumber` කියවිය හැකි බව පරිපාලකයින් සැලකිල්ලට ගත යුතුය.

## 2. කැමැත්ත මත පදනම් වූ පරිශීලක නාමාවලිය (Opt-In Consent Directory — v1.3.0)
- **පෙරනිමියෙන් අක්‍රියයි (`OFF`):** සියලුම නව සහ දැනට සිටින පරිශීලකයින්ගේ `directoryConsent` අගය `false` ලෙස පවතී. කිසිදු පැරණි `userProfiles` ගිණුමක් ස්වයංක්‍රීයව ප්‍රසිද්ධ නොකෙරේ.
- **UID සහ Email ආරක්ෂණය:** පරිශීලකයා කැමැත්ත ලබා දුන් විට පමණක් `publicUserDirectory/{randomDocId}` තුළ ගබඩා වන්නේ `displayName`, `mobileNumber`, `createdAt`, `updatedAt` පමණි.
  - Document ID එක Firebase UID නොව අහඹු ID එකකි.
  - UID, Email Address, Password, හෝ Auth Token කිසිවක් `publicUserDirectory` හි ගබඩා නොවේ.
- **ක්ෂණික ඉවත් කිරීම:** පරිශීලකයා Profile හි Toggle එක `OFF` කළ වහාම `WriteBatch` මඟින් `publicUserDirectory` හා `userDirectoryOwners` ලේඛන සම්පූර්ණයෙන් මකා දමනු ලැබේ.

## 3. සාමාන්‍ය USER ගිණුම් වලින් Firebase UID සැඟවීම
- සාමාන්‍ය `USER` භූමිකාව ඇති පරිශීලකයින්ට ProfileDialog තුළ හෝ වෙනත් කිසිදු තිරයක Firebase Auth UID හෝ Copy UID බොත්තම ප්‍රදර්ශනය නොවේ.
- `Admin Reference` (UID) දිස්වන්නේ `ADMIN` භූමිකාව ඇති පරිපාලකයින්ට පමණි.

## 4. දත්ත අවමකරණය සහ Zero-Trust Firestore Rules
- **`officers/{contactId}`:** `displayName` සහ `mobileNumber` පමණි. Client delete සැමට තහනම් (`allow delete: if false`).
- **`userProfiles/{uid}`:** තම ගිණුම පමණක් Create/Read/Update කළ හැක. `role`/`admin`/`active` වැනි fields Client වෙතින් ලිවීම තහනම්ය.
- **`adminUsers/{uid}`:** පරිපාලක බලතල (`role == "admin"`, `active == true`) Firebase Console තුළින් පමණක් පාලනය කෙරේ; Client writes සම්පූර්ණයෙන්ම තහනම්ය.

## 5. Secret, Credential & Update Verification Hygiene
- `.env`, `local.properties`, `google-services.json`, `*.jks`, `*.keystore`, සහ `private-data/` `.gitignore` මඟින් අවහිර කර ඇත.
- Google Sign-In ගිණුම් කිසිවිටෙකත් password ඉල්ලන්නේ හෝ ගබඩා කරන්නේ නැත.
- GitHub Live APK Update ස්ථාපනයට පෙර **Package ID**, **Higher VersionCode**, **Signing Certificate SHA-256**, සහ **Release `.sha256` Checksum** පරීක්ෂා කෙරේ.
