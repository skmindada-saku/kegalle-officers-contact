# GitHub වෙත Upload කරන පියවර (UPLOAD_TO_GITHUB_SI.md)

ව්‍යාපෘතිය `https://github.com/skmindada-saku/kegalle-officers-contact` වෙත Upload කිරීම සඳහා පහත පියවර අනුගමනය කරන්න:

## 1. පෞද්ගලික ගොනු නොමැති බව තහවුරු කිරීම
Upload කිරීමට පෙර පහත ගොනු Git වෙත එකතු වී නොමැති බව `git status` මඟින් පරීක්ෂා කරන්න:
- `.env` / `local.properties`
- `*.jks` / `*.keystore` (තාවකාලික test keystores ඇතුළුව)
- `private-data/` හෝ සැබෑ නිලධාරී CSV ගොනු
- `build/` හෝ `.build-outputs/`

## 2. Git Initialize සහ Commit කිරීම
```bash
git init
git branch -M main
git remote add origin https://github.com/skmindada-saku/kegalle-officers-contact.git
git status
git add .
git commit -m "Release v1.2.0: Automatic registration, Google Sign-In, Admin role management"
git push -u origin main
```

## 3. පළමු නිල v1.2.0 Release APK එක සෑදීම
1. `GITHUB_SETUP_GUIDE_SI.md` අනුව GitHub Secrets (`FIREBASE_*`, `SIGNING_KEY_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) සහ Variable (`GOOGLE_WEB_CLIENT_ID`) සකසන්න.
2. Tag එක Push කරන්න:
```bash
git tag v1.2.0
git push origin v1.2.0
```
3. GitHub Repository -> **Actions** tab හි Build එක සාර්ථක වූ පසු **Releases** කොටසේ `kegalle-police-contacts-v1.2.0.apk` සහ `.sha256` ගොනුව දිස්වේ.


## v1.2.1 source upload සහ release
මෙම සංස්කරණයේ `tools/Publish-GitHub-Release.ps1` භාවිත කරන්න. එය project root එකේ Git ආරම්භ කර, private config files ignore වී ඇති බව පරීක්ෂා කර, source push කර `v1.2.1` tag එක push කරයි. GitHub Actions මඟින් signed APK එක Release එකට publish කරයි.
