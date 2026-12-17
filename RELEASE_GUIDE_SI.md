# v1.4.0 පූර්ව-නිකුතු සහ ආරක්ෂක මාර්ගෝපදේශය

**තත්ත්වය:** v1.4.0 Source Update Candidate — තවම GitHub වෙත ප්‍රකාශයට පත් කර නැත.

## 1. තහවුරු කළ Version සැකසුම්

- පෙර නිල Release: `v1.3.0`, `versionCode = 6`
- නව Source Candidate: `v1.4.0`, `versionCode = 7`
- `applicationId = lk.police.kegallecontacts`
- `namespace = com.example`
- `minSdk = 24`, `compileSdk = 37`, `targetSdk = 37`

## 2. අනිවාර්ය පූර්ව-නිකුතු පරීක්ෂාව

1. `tools/Prepare-v1.4.0-Validation.ps1` මඟින් වෙනම වැඩපිටපතක unit tests සහ Debug APK build කරන්න.
2. Debug APK එක Android 7/API 24 උපාංගයක සහ නව Android 17/API 37 උපාංගයක පරීක්ෂා කරන්න. අතරමැදි Android අනුවාද සහ විවිධ තිර ප්‍රමාණ හැකි පමණ පරීක්ෂා කරන්න.
3. Sinhala / English, Login, Admin / USER permissions, contacts, search, More menu, Live Cloud Sync සහ non-blocking update dialog පරීක්ෂා කරන්න.
4. Firebase Auth සහ Firestore live behavior සැබෑ පරීක්ෂණ ගිණුමකින් පරීක්ෂා කරන්න. Production දත්ත වෙනස් නොකරන්න.
5. Release APK එක නිපදවීමේදී දැනටමත් භාවිත වන production signing certificate එකම තහවුරු කරන්න. අපේක්ෂිත SHA-256: `BE2751D73D809A1B9B96678E7991CE352371EF38EB823BFF37ED5054F7A2C158`.
6. GitHub Actions මඟින් tests, signed APK, signature verification සහ SHA-256 checksum සියල්ල සාර්ථක බව තහවුරු කරන්න.

## 3. Release ආරක්ෂාව

- **නව keystore එකක් සාදන්න එපා.** දැනට තිබෙන production release keystore එක වෙනස් කිරීම, මකා දැමීම හෝ ප්‍රතිස්ථාපනය කිරීම නොකරන්න.
- `.env`, `local.properties`, `google-services.json`, `.jks`, `.keystore`, මුරපද සහ tokens ZIP හෝ Git commit එකට ඇතුළත් නොකරන්න.
- `firestore.rules` මෙම v1.4.0 වෙනස්කම්වලදී වෙනස් කර නැත. Firebase Rules deploy කිරීම වෙනම සමාලෝචනයක් සහ පැහැදිලි අනුමැතියක් නොමැතිව නොකරන්න.
- `tools/Publish-GitHub-Release.ps1` Git commit/push සහ version tag push කරයි. එය Debug පරීක්ෂාව සඳහා නොවේ; පැහැදිලි අනුමැතිය ලැබෙන තුරු ධාවනය නොකරන්න.
- Validation script එක GitHub push, tag, release හෝ Firebase deploy කිසිවක් සිදු නොකරයි.

## 4. GitHub Release

පරීක්ෂණ, උපාංග සත්‍යාපනය සහ signing certificate තහවුරු කිරීමෙන් පසුව පමණක්, පරිශීලක අනුමැතියෙන් GitHub Release ක්‍රියාවලිය වෙනම ආරම්භ කරන්න. GitHub Actions workflow එක `v*` tag push එකකින් ක්‍රියාත්මක වන බැවින්, tag එකක් සෑදීම Release එකක් ප්‍රකාශයට පත් කළ හැකි ක්‍රියාවකි.
