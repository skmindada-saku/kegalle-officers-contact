# Firebase සැකසුම් මාර්ගෝපදේශය (FIREBASE_SETUP_GUIDE_SI.md — v1.3.0)

## 1. Firebase ව්‍යාපෘති තොරතුරු
- **Project ID:** `kegalle-police-contacts`
- **Android App ID:** `1:357052533342:android:1ed4f83ed83ca4422582cf`
- **Package Name (`applicationId`):** `lk.police.kegallecontacts`
- **Firestore Region:** `asia-south1`
- **Plan:** Spark (බිල්පත් ස්වයංක්‍රීයව Upgrade නොකරන්න)
- **Signing Keystore SHA-256:** `BE2751D73D809A1B9B96678E7991CE352371EF38EB823BFF37ED5054F7A2C158`

## 2. Firebase Authentication Providers සක්‍රිය කිරීම
Firebase Console -> **Authentication -> Sign-in method** වෙත ගොස්:
1. **Email/Password:** Enable කරන්න (සාමාන්‍ය Email/Password පමණක් Enable කරන්න).
2. **Google:** Enable කරන්න (Support email ලෙස පරිපාලක Email ලිපිනය තෝරන්න).
3. **Anonymous:** අනිවාර්යයෙන් **Disabled** තබන්න.
4. **Google SHA Fingerprints:** Release හා Debug SHA-1 / SHA-256 Fingerprints Firebase Console -> Project Settings -> Your Apps තුළ එක් කර ඇති බව තහවුරු කරන්න.

## 3. v1.3.0 Firestore Security Rules යෙදවීම (අනිවාර්යයි)
v1.3.0 හි නව **Registered Users** කැමැත්ත මත පදනම් වූ නාමාවලිය ක්‍රියාත්මක වීමට නව `firestore.rules` ගොනුව Firebase Console වෙත ප්‍රකාශයට පත් කළ යුතුය:

1. Firebase Console -> **Firestore Database** (`asia-south1`) -> **Rules** tab විවෘත කරන්න.
2. ව්‍යාපෘතියේ root හි ඇති `firestore.rules` ගොනුවේ සම්පූර්ණ අන්තර්ගතය Copy/Paste කර **Publish** ක්ලික් කරන්න (හෝ Firebase CLI මඟින් `firebase deploy --only firestore:rules` ක්‍රියාත්මක කරන්න).

### Collections ව්‍යුහය (v1.3.0)
- `officers/{contactId}`:
  - Fields: `displayName` (string), `mobileNumber` (string) පමණි.
  - කියවීම: සත්‍යාපිත Email හෝ Google පරිශීලකයෙකුට (`isVerifiedUser()`).
  - එකතු කිරීම / සංස්කරණය: `ADMIN` හට පමණි (`isAdmin()`). මකාදැමීම තහනම් (`false`).
- `userProfiles/{uid}`:
  - Fields: `displayName` (string), `mobileNumber` (string), සහ විකල්ප `directoryConsent` (bool).
  - තමන්ගේ ගිණුම පමණක් Create/Read/Update කළ හැක. `role`/`admin`/`active` වැනි අමතර fields ප්‍රතික්ෂේප කෙරේ.
- `publicUserDirectory/{randomDocId}` *(v1.3.0 නව Collection)*:
  - Fields: `displayName` (string), `mobileNumber` (string), `createdAt` (timestamp), `updatedAt` (timestamp).
  - UID, Email, Password හෝ Token කිසිවක් ගබඩා නොවේ. Document ID එක UID නොව අහඹු ID එකකි.
  - කියවීම: සත්‍යාපිත පරිශීලකයින්ට (`isVerifiedUser()`).
  - ලිවීම / ඉවත් කිරීම: App එක තුළින් `WriteBatch` හරහා `userDirectoryOwners/{uid}` හිමිකාරිත්ව සම්බන්ධතාව සමඟ පමණක් සත්‍යාපනය කෙරේ.
- `userDirectoryOwners/{uid}` *(v1.3.0 පෞද්ගලික Ownership Collection)*:
  - Field: `publicDocId` (string). තම `uid` ලේඛනය පමණක් කියවීම/ලිවීම කළ හැක. අන් අයගේ `userDirectoryOwners` කියවිය නොහැක.
- `adminUsers/{uid}`:
  - Fields: `role: "admin"`, `active: true` (Firebase Console තුළින් පමණක් නිර්මාණය/වෙනස් කෙරේ).
- `userAccess/{uid}` *(පැරණි v1.1.1 collection)*:
  - සාමාන්‍ය පිවිසුම සඳහා තවදුරටත් භාවිත නොවේ; client ප්‍රවේශය නව rules මඟින් අවහිර කර ඇත.

## 4. Environment Configuration (Secrets)
- **AI Studio Secrets Panel** සහ **GitHub Actions Secrets/Variables** හි පහත Keys සකසා ඇති බව තහවුරු කරන්න:
  - `FIREBASE_API_KEY`
  - `FIREBASE_APP_ID`
  - `FIREBASE_PROJECT_ID`
  - `GITHUB_OWNER` = `skmindada-saku`
  - `GITHUB_REPO` = `kegalle-officers-contact`
  - `GOOGLE_WEB_CLIENT_ID`
- කිසිවිටෙක `.env`, `local.properties` හෝ Keystore ගොනු Git වෙත Commit නොකරන්න.
