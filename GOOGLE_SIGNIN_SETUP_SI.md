# Google Sign-In සැකසුම් මාර්ගෝපදේශය (GOOGLE_SIGNIN_SETUP_SI.md)

Kegalle Police Officer's Contact App v1.2.1 හි **Continue with Google** ක්‍රියාත්මක කිරීම සඳහා Jetpack Credential Manager සහ Google ID Token සත්‍යාපනය භාවිත කෙරේ.

## 1. Release සහ Debug SHA-1 / SHA-256 Fingerprints ලබාගැනීම

ඔබගේ Release Keystore (`my-upload-key.jks` හෝ `kegalle-release.jks`) සහ Debug Keystore සඳහා Fingerprints ලබාගන්න:

```bash
keytool -list -v -keystore kegalle-release.jks -alias kegallecontacts
```

Output එකෙන් **SHA1** සහ **SHA256** අගයන් පිටපත් කරගන්න.

## 2. Firebase Console තුළ SHA Fingerprints එක් කිරීම

1. Firebase Console -> **Project Settings (`kegalle-police-contacts`)** වෙත යන්න.
2. **Your apps** යටතේ `lk.police.kegallecontacts` Android App එක තෝරන්න.
3. **Add fingerprint** ඔබා Debug සහ Release Keystore දෙකේම **SHA-1** සහ **SHA-256** අගයන් එක් කරන්න.

## 3. Google Sign-In සහ Web Client ID ලබාගැනීම

1. Firebase Console -> **Authentication -> Sign-in method -> Google** විවෘත කර **Enable** කරන්න.
2. **Web SDK configuration** කොටස දිගහැර එහි ඇති **Web client ID** (උදා: `357052533342-xxxxxxxxxxxx.apps.googleusercontent.com`) පිටපත් කරගන්න.
   *(වැදගත්: Android Client ID නොව **Web Client ID** භාවිත කළ යුතුය!)*

## 4. GOOGLE_WEB_CLIENT_ID සකසන ස්ථාන

1. **AI Studio Secrets Panel:**
   - Key: `GOOGLE_WEB_CLIENT_ID`
   - Value: `<ඔබගේ Web Client ID එක>`
2. **GitHub Repository Settings -> Secrets and variables -> Actions -> Variables (හෝ Secrets):**
   - Name: `GOOGLE_WEB_CLIENT_ID`
   - Value: `<ඔබගේ Web Client ID එක>`
3. **Local Build (`.env` හෝ `local.properties`):**
   - `GOOGLE_WEB_CLIENT_ID=<ඔබගේ Web Client ID එක>`

## 5. පරිශීලක පැතිකඩ (Google Sign-In පසු)

- Google Sign-In සාර්ථක වූ පසු `userProfiles/{UID}` ලේඛනය ස්වයංක්‍රීයව නිර්මාණය වේ.
- Google ගිණුමේ දුරකථන අංකය නොමැති නම් App එක තුළ දුරකථන අංකය සම්පූර්ණ කිරීමට මෘදු සිහිකැඳවීමක් (Profile Banner) දිස්වේ.
