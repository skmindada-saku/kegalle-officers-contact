# Firebase සැකසුම් මාර්ගෝපදේශය (FIREBASE_SETUP_GUIDE_SI.md — v1.2.1)

## 1. Firebase ව්‍යාපෘති තොරතුරු
- **Project ID:** `kegalle-police-contacts`
- **Android App ID:** `1:357052533342:android:1ed4f83ed83ca4422582cf`
- **Package Name (`applicationId`):** `lk.police.kegallecontacts`
- **Firestore Region:** `asia-south1`
- **Plan:** Spark (බිල්පත් ස්වයංක්‍රීයව Upgrade නොකරන්න)

## 2. Firebase Authentication Providers සක්‍රිය කිරීම
Firebase Console -> **Authentication -> Sign-in method** වෙත ගොස්:
1. **Email/Password:** Enable කරන්න (Email link sign-in අවශ්‍ය නොවේ, සාමාන්‍ය Email/Password පමණක් Enable කරන්න).
2. **Google:** Enable කරන්න (Support email ලෙස පරිපාලක Email ලිපිනය තෝරන්න).
3. **Anonymous:** අනිවාර්යයෙන් **Disabled** තබන්න.
4. *(විකල්ප Phone OTP Extension සඳහා පමණක්)*: Spark සැලැස්මේදී SMS OTP නිෂ්පාදන භාවිතය සඳහා Blaze සැලැස්ම සහ Play Integrity අවශ්‍ය වේ; එබැවින් v1.2.1 හි Phone OTP විකල්ප සැලසුමක් ලෙස පමණක් පවතී.

## 3. Firestore Database & Security Rules යෙදවීම
1. Firebase Console -> **Firestore Database** (`asia-south1`) විවෘත කරන්න.
2. ව්‍යාපෘතියේ root හි ඇති `firestore.rules` ගොනුවේ සම්පූර්ණ අන්තර්ගතය **Firestore Rules** tab එකට Copy/Paste කර **Publish** කරන්න (හෝ Firebase CLI හරහා `firebase deploy --only firestore:rules` ක්‍රියාත්මක කරන්න).

### Collections ව්‍යුහය
- `officers/{contactId}`: `displayName` (string), `mobileNumber` (string) පමණි.
  - කියවීම: සත්‍යාපිත ඕනෑම පරිශීලකයෙකුට (`isSignedIn()`).
  - එකතු කිරීම / සංස්කරණය: `ADMIN` හට පමණි (`isAdmin()`).
  - මකාදැමීම (`delete`): සැමට තහනම් (`false`).
- `userProfiles/{uid}`: `displayName` (string), `mobileNumber` (string) පමණි.
  - තමන්ගේ ගිණුම පමණක් Create/Read/Update කළ හැක. `role`/`admin` වැනි අමතර fields ප්‍රතික්ෂේප කෙරේ.
- `adminUsers/{uid}`: `role: "admin"`, `active: true` (Firebase Console තුළින් පමණක් නිර්මාණය/වෙනස් කෙරේ).
- `userAccess/{uid}` (v1.1.1 පැරණි collection): v1.2.1 හිදී සාමාන්‍ය login සඳහා අවශ්‍ය නොවේ; client ප්‍රවේශය නව rules මඟින් අවහිර කර ඇත.

## 4. Environment Configuration (Secrets)
- **AI Studio Secrets Panel** හි පහත Keys සකසා ඇති බව තහවුරු කරන්න:
  - `FIREBASE_API_KEY`
  - `FIREBASE_APP_ID`
  - `FIREBASE_PROJECT_ID`
  - `GITHUB_OWNER` = `skmindada-saku`
  - `GITHUB_REPO` = `kegalle-officers-contact`
  - `GOOGLE_WEB_CLIENT_ID` = *(GOOGLE_SIGNIN_SETUP_SI.md අනුව ලබාගත් Web Client ID)*
- කිසිවිටෙක `.env`, `local.properties` හෝ Keystore ගොනු Git වෙත Commit නොකරන්න.
