# ආරක්ෂාව සහ පෞද්ගලිකත්ව සටහන (SECURITY_AND_PRIVACY_SI.md — v1.2.1)

## 1. Open Directory පෞද්ගලිකත්ව අනතුරු ඇඟවීම (වැදගත්)
- v1.2.1 නව ප්‍රතිපත්තිය අනුව Google Sign-In හෝ සත්‍යාපිත Email/Password මඟින් පිවිසෙන **සෑම සාමාන්‍ය පරිශීලකයෙකුටම (`USER`)** `officers` නාමාවලිය කියවීමේ ප්‍රවේශය ස්වයංක්‍රීයව හිමිවේ.
- එබැවින් Firebase Console හි Email/Password හෝ Google Sign-In ඕනෑම අයෙකුට විවෘත කර ඇති විට, ගිණුමක් සාදා Email verify කරන ඕනෑම පුද්ගලයෙකුට නාමාවලියේ ඇති `displayName` සහ `mobileNumber` කියවිය හැකි බව පරිපාලකයින් සැලකිල්ලට ගත යුතුය.
- අනාගතයේදී දැඩි ආයතනික සීමාවක් අවශ්‍ය වුවහොත් Google Workspace domain සීමාවක් හෝ `adminUsers`/domain rule එකක් එක් කළ හැක.

## 2. දත්ත අවමකරණය (Data Minimization)
- **`officers/{contactId}`:** ගබඩා වන්නේ `displayName` සහ `mobileNumber` පමණි. NIC, Branch, Duty Detail, Status හෝ වෙනත් සංවේදී දත්ත Cloud වෙත upload නොකෙරේ.
- **`userProfiles/{uid}`:** ගබඩා වන්නේ `displayName` සහ `mobileNumber` පමණි. කිසිවිටෙක මුරපද, OTP, Token, හෝ `role`/`admin`/`active` වැනි privilege fields ගබඩා නොකෙරේ.
- **Contact Delete අක්‍රියයි:** Client හරහා කිසිදු `officers` හෝ `userProfiles` ලේඛනයක් Delete කළ නොහැක (`allow delete: if false`).

## 3. Role Escalation වැළැක්වීම (Zero-Trust Rules)
- පරිපාලක බලතල තීරණය වන්නේ `adminUsers/{UID}` (`role == "admin"` සහ `active == true`) මත පමණි.
- `adminUsers` වෙත Client writes (`create`, `update`, `delete`) සම්පූර්ණයෙන්ම තහනම්ය.
- Normal `USER` හට `officers` වෙත ලිවීමට, CSV Import කිරීමට, හෝ වෙනත් අයගේ `userProfiles` කියවීමට/වෙනස් කිරීමට නොහැක.

## 4. Secret & Key Hygiene
- `.env`, `local.properties`, `google-services.json`, `*.jks`, `*.keystore`, සහ `private-data/` `.gitignore` මඟින් අවහිර කර ඇත.
- App APK වෙතින් Live Update කරන විට Package ID, VersionCode, සහ Signing Certificate SHA-256 පරීක්ෂා කෙරේ.
