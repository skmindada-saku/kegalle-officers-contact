# යාවත්කාලීන පද්ධතිය – Kegalle Police Contacts v1.2.1

## දැනට සකසා ඇති දේ
- App එක GitHub Public Releases API එකෙන් නවතම release එක පරීක්ෂා කරයි.
- නව version එකක් තිබේ නම් update banner/dialog පෙන්වයි.
- APK එක බාගත කර package name, versionCode සහ දැනට ස්ථාපිත signing certificate එක පරීක්ෂා කරයි.
- අත්සන නොගැළපෙන APK එකක් ස්ථාපනය කිරීමට ඉඩ නොදේ.
- Android installer එක විවෘත කරන්නේ පරිශීලකයාගේ අවසරය ලබාගැනීමටය; නිහඬව ස්ථාපනය නොකරයි.

## දේශීය Release APK එකක් සෑදීම
1. PowerShell විවෘත කර project folder එකට යන්න.
2. පහත විධානය ධාවනය කරන්න:

```powershell
Set-Location 'D:\KegallePoliceContacts\Source'
.	ools\Build-APK.ps1 -BuildType Release
```

3. පළමු වරට Firebase API Key එක අසනු ඇත. Firebase Console → Project settings → General → Your apps → Android app හි Web API Key එක ලබා දෙන්න. Google Web Client ID තවම නොමැති නම් Enter ඔබා පසුව එක් කළ හැක.
4. Script එක `.env` ගොනුව local-only ලෙස සුරකියි. `.env` GitHub වෙත upload නොකරන්න.
5. ස්ථිර signing keystore එක `D:\Secure\KegallePoliceContacts\kegalle-release.jks` සහ alias `kegallecontacts` භාවිත කරයි. මුරපද terminal එකේ සඟවා ඇතුළත් වේ.
6. Unit tests සාර්ථක වූ පසු signed APK එක මෙහි ලැබේ:
   `appuild\outputspkeleasepp-release.apk`

## GitHub වෙත Source එක upload කර Release නිකුත් කිරීම
1. GitHub repository secrets දැනටමත් සකසා ඇති බව තහවුරු කරන්න: `FIREBASE_API_KEY`, `FIREBASE_APP_ID`, `FIREBASE_PROJECT_ID`, `SIGNING_KEY_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
2. `KEY_ALIAS` secret එක `kegallecontacts` විය යුතුය. `GOOGLE_WEB_CLIENT_ID` GitHub Actions Variable හෝ Secret ලෙස එක් කරන්න.
3. Source folder එකේ PowerShell එකෙන් ධාවනය කරන්න:

```powershell
.	ools\Publish-GitHub-Release.ps1
```

4. GitHub Actions workflow එක unit tests ධාවනය කර, signed APK එක build කර, SHA-256 checksum එක සමඟ Public Release `v1.2.1` නිර්මාණය කරයි.
5. Action එක සාර්ථක වූ පසු පමණක් දුරකථනයේ App → Update පරීක්ෂා කරන්න.

## වැදගත්
- Repository එක Public වීමෙන් ඕනෑම කෙනෙකුට APK download කළ හැක. Release publish කිරීම GitHub repository write/admin අවසර ඇති අයට පමණි.
- Update එකක් ස්ථාපනය කිරීමට Android පරිශීලකයාගේ අවසරය අවශ්‍යය.
- ඉදිරි සෑම release එකකදීම `versionName` සහ `versionCode` දෙකම වැඩි කරන්න; එකම keystore/alias එක තබාගන්න.
- දැනට v1.2.0 ස්ථාපනය කර ඇති දුරකථන සඳහා v1.2.1 compatible update එකකි. v1.1.1 debug-signed build එකක් තිබේ නම් release signature එක වෙනස් නිසා එයට in-place update නොවිය හැක.
