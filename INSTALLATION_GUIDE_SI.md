# ස්ථාපන මාර්ගෝපදේශය (Installation Guide — Sinhala)

## 1. පද්ධති අවශ්‍යතා
- **Android උපාංගය:** Android 7.0 (API 24) හෝ ඊට ඉහළ (Android 15 දක්වා සහය දක්වයි).
- **අන්තර්ජාල සම්බන්ධතාව:** පළමු පිවිසුම (Login), CSV Import, සහ Online Update පරීක්ෂාව සඳහා අවශ්‍ය වේ.

## 2. APK එක ස්ථාපනය කිරීම
1. GitHub Releases වෙතින් හෝ පරිපාලක විසින් ලබා දෙන නිල අත්සන් කළ APK ගොනුව (`kegalle-police-contacts-v1.1.1.apk`) උපාංගයට බාගත කරන්න.
2. APK ගොනුව Open කළ විට **"Install unknown apps"** අවසරය ඉල්ලුවහොත් Settings වෙත ගොස් අදාළ ගොනු කළමනාකරුට හෝ Browser එකට අවසර ලබා දෙන්න.
3. **Install** ඔබා ස්ථාපනය සම්පූර්ණ කරන්න.

> **වැදගත් (1.1.0 සිට යාවත්කාලීන කිරීම):** දැනටමත් උපාංගවල 1.1.0 අනුවාදය ස්ථාපනය කර ඇත්නම්, 1.1.1 APK එක එම **මුල් Release Keystore එකෙන්ම** Sign කර තිබිය යුතුය. වෙනත් Keystore එකකින් Sign කළහොත් Android පද්ධතිය Upgrade කිරීම ප්‍රතික්ෂේප කරයි.

## 3. පළමු වරට භාවිත කිරීම
1. **Setup Required පණිවිඩය පෙනේ නම්:** APK එක Build කිරීමට පෙර Firebase Credentials (`FIREBASE_API_KEY`, `FIREBASE_APP_ID`, `FIREBASE_PROJECT_ID`) සකසා නොමැත. `FIREBASE_SETUP_GUIDE_SI.md` අනුගමනය කර නැවත Build කරන්න.
2. **නිලධාරී පිවිසුම:** Firebase පරිපාලක විසින් ඔබට ලබා දුන් Email Address සහ Password ඇතුළත් කර **පිවිසෙන්න (Login)** ඔබන්න.
3. පරිපාලක විසින් Firestore හි `userAccess/{UID}` ලේඛනයේ `active: true` සකසා ඇති බව තහවුරු වූ පසු **නිලධාරී සම්බන්ධතා** ලැයිස්තුව දිස්වනු ඇත.

## 4. Online APK Update භාවිතය
1. App එක විවෘත කළ විට හෝ ඉහළ තීරුවේ **යාවත්කාලීන පරීක්ෂා කරන්න** අයිකනය එබූ විට GitHub Public Releases පරීක්ෂා වේ.
2. නව අනුවාදයක් ඇත්නම් **APK බාගත කරන්න** ඔබන්න.
3. App එක විසින් APK Package Name, Version Code (Downgrade වැළැක්වීම) සහ Signing Certificate SHA-256 පරීක්ෂා කර සත්‍යාපනය වූ පසු **යාවත්කාලීනය ස්ථාපනය කරන්න** බොත්තම පෙන්වයි. User ගේ අනුමැතියෙන් පමණක් Android System Installer විවෘත වේ.
