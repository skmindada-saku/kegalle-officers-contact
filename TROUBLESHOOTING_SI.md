# ගැටළු නිරාකරණ මාර්ගෝපදේශය (TROUBLESHOOTING_SI.md — v1.2.1)

## 1. Google Sign-In දෝෂ
- **"GOOGLE_WEB_CLIENT_ID අවශ්‍ය වේ" / NoCredentialException:**
  1. `GOOGLE_SIGNIN_SETUP_SI.md` අනුව Firebase Console -> Authentication -> Google -> **Web SDK configuration** හි ඇති **Web Client ID** (Android Client ID නොවේ) ලබාගෙන AI Studio Secrets / GitHub Variable / `.env` හි `GOOGLE_WEB_CLIENT_ID` ලෙස සකසන්න.
  2. APK එක Sign කර ඇති Keystore එකේ **SHA-1** සහ **SHA-256** Firebase Console (`lk.police.kegallecontacts`) වෙත එක් කර ඇති බව තහවුරු කරන්න.
  3. දුරකථනයේ අවම වශයෙන් එක් Google ගිණුමක්වත් Sign in වී Google Play Services යාවත්කාලීන වී තිබිය යුතුය.

## 2. Email Verification ගැටළු
- **"විද්‍යුත් තැපෑල තවම සත්‍යාපනය කර නොමැත":**
  - Inbox මෙන්ම **Spam / Junk** folder පරීක්ෂා කරන්න.
  - Link එක Click කළ පසු App එකේ **"මම Email සත්‍යාපනය කළා — ඉදිරියට යන්න"** බොත්තම ඔබන්න.
  - Link කල් ඉකුත් වී ඇත්නම් **"සත්‍යාපන Email නැවත යවන්න"** භාවිත කරන්න.

## 3. Admin Dashboard / Add / Edit / CSV නොපෙනීම
- සාමාන්‍ය `USER` ගිණුම් වලට Add `+`, Edit, සහ CSV Import නොපෙනේ.
- Admin වීමට Firebase Console -> Firestore -> `adminUsers/{UID}` ලේඛනයේ `role = "admin"` (string) සහ `active = true` (boolean) සකසා තිබිය යුතුය (`ADMIN_BOOTSTRAP_GUIDE_SI.md` බලන්න).
- `officers` Collection වෙත ලිවීමට උත්සාහ කිරීමේදී `PERMISSION_DENIED` ලැබේ නම් `firestore.rules` නවතම අනුවාදය Firebase Console වෙත Publish කර ඇති බව තහවුරු කරන්න.

## 4. GitHub Live Update දෝෂ
- **HTTP 404:** `GITHUB_OWNER=skmindada-saku` සහ `GITHUB_REPO=kegalle-officers-contact` නිවැරදිද, Repository එක **Public** ද, සහ අවම වශයෙන් එක් Published Public Release (`draft: false`) එකක්වත් ඇත්දැයි පරීක්ෂා කරන්න.
- **Signing Key නොගැළපේ:** දුරකථනයේ ස්ථාපිත App එක Debug Keystore එකකින්ද Release APK එක Release Keystore එකකින්ද Sign කර ඇත්නම් Android හි සෘජු update කළ නොහැක — පැරණි Debug App එක Uninstall කර Release APK එක ස්ථාපනය කරන්න.

## 5. Phone OTP ගැටළුව
- Firebase Spark සැලැස්ම මත නිෂ්පාදන SMS OTP සීමිත බැවින් Phone OTP විකල්ප extension එකක් ලෙස පමණක් තබා ඇත. කරුණාකර Google හෝ Email/Password මඟින් පිවිසෙන්න.
