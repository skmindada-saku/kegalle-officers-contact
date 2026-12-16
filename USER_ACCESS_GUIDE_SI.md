# පරිශීලක ප්‍රවේශ පාලන මාර්ගෝපදේශය (User Access Guide — Sinhala)

## 1. ප්‍රවේශ ආකෘතිය (Allowlist Model)
මෙම පද්ධතිය තුළ Self-registration නොමැත. Firebase Authentication ගිණුමක් තිබීම පමණක් Contact List බැලීමට ප්‍රමාණවත් නොවේ; සෑම පරිශීලකයෙකුටම Cloud Firestore හි `userAccess` Collection තුළ අනුමත ලේඛනයක් තිබිය යුතුය.

- **Collection:** `userAccess`
- **Document ID:** පරිශීලකයාගේ Firebase Auth **UID**
- **Field:** `{ "active": true }`

## 2. නව නිලධාරියෙකුට ප්‍රවේශය ලබා දීම
1. Firebase Console -> **Authentication -> Users -> Add user** වෙතින් නිලධාරියාගේ Email සහ Password සාදන්න.
2. සෑදුණු **User UID** පිටපත් කරන්න.
3. Firestore Database -> `userAccess` Collection තුළ Document ID = `<User UID>` ලෙස නව Document එකක් සාදා `active` (boolean) = `true` එක් කරන්න.

## 3. ප්‍රවේශය අවලංගු කිරීම (Access Revocation)
1. Firestore Database -> `userAccess/{UID}` ලේඛනය විවෘත කර `active` අගය `false` ලෙස වෙනස් කරන්න (හෝ ලේඛනය Delete කරන්න).
2. දැනට App එක භාවිත කරමින් සිටින Online පරිශීලකයෙකුගේ උපාංගයේ Real-time Listener මඟින් එය ක්ෂණිකව හඳුනාගෙන:
   - Contact ප්‍රවේශය නවත්වයි.
   - ස්වයංක්‍රීයව Logout කරයි.
   - Login Screen එකට යොමු කර **"අනුමැතිය නොමැත — ඔබගේ ප්‍රවේශ අනුමැතිය අවලංගු කර ඇත"** පණිවිඩය පෙන්වයි.

## 4. Offline සීමාව (වැදගත්)
> **Offline Access Revocation සීමාව:** පරිශීලකයාගේ දුරකථනයේ අන්තර්ජාල සම්බන්ධතාව විසන්ධි වී (Offline) තිබෙන විට Admin විසින් `active: false` කළහොත්, දුරකථනය නැවත අන්තර්ජාලය හරහා Firebase Server වෙත සම්බන්ධ වන තුරු එම අවලංගු කිරීම හඳුනාගත නොහැකිය. Offline විට කලින් Cache වූ දත්ත පමණක් පෙනෙන අතර Server සමඟ සම්බන්ධ වූ සැණින් ප්‍රවේශය අවහිර වී Logout වේ.

## 5. Contact Delete කිරීම
App එක තුළ Contact Delete කිරීමට කිසිදු බොත්තමක් හෝ Security Rule අවසරයක් නොමැත. වැරදි Contact එකක් ඉවත් කිරීමට අවශ්‍ය නම් Firebase පරිපාලක විසින් **Firebase Console -> Firestore -> officers** හරහා පමණක් Delete කළ යුතුය.
