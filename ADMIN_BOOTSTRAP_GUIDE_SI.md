# පරිපාලක සැකසීම සහ v1.1.1 ගිණුම් සංක්‍රමණය (ADMIN_BOOTSTRAP_GUIDE_SI.md)

v1.2.0 හිදී සාමාන්‍ය පරිශීලකයින් (`USER`) සහ පරිපාලකයින් (`ADMIN`) පැහැදිලිව වෙන් කර ඇත. App එක තුළින් කිසිදු පරිශීලකයෙකුට තමන්ම Admin බවට පත්විය නොහැක.

## 1. පළමු Admin ගිණුම Bootstrap කිරීම

1. පළමුව Admin විය යුතු පුද්ගලයා App එකේ **Continue with Google** හෝ **Email/Password Registration** මඟින් සාමාන්‍ය පරිශීලකයෙකු ලෙස Sign in වී Email සත්‍යාපනය සම්පූර්ණ කරන්න.
2. App එක තුළ **Profile (මගේ පැතිකඩ)** විවෘත කර **Firebase UID** පිටපත් කරගන්න (හෝ Firebase Console -> **Authentication -> Users** වෙතින් UID පිටපත් කරන්න).
3. Firebase Console -> **Firestore Database** වෙත ගොස් **`adminUsers`** නමින් Collection එකක් ආරම්භ කරන්න (දැනටමත් ඇත්නම් එයට යන්න).
4. **Add document** ඔබා:
   - **Document ID:** `<Admin ගේ Firebase Auth UID එක>` (ලැබුණු UID එක හරියටම)
   - Field 1: `role` (`string`) = `admin`
   - Field 2: `active` (`boolean`) = `true`
5. **Save** ඔබන්න. App එක තත්පර කිහිපයකින් සජීවීව (`ADMIN` Badge + `+` Add FAB + Edit + CSV Import + Admin Panel) පරිපාලක අතුරුමුහුණතට මාරු වේ.

## 2. Admin බලතල අවලංගු කිරීම (Real-time Revocation)

- Firebase Console හි `adminUsers/{UID}` ලේඛනයේ `active` අගය `false` කළ සැණින් (හෝ ලේඛනය Delete කළ සැණින්) App එකේ පරිපාලක පැනලය සහ Edit/CSV බොත්තම් ස්වයංක්‍රීයව ඉවත් වී සාමාන්‍ය `USER` මාදිලියට පත්වේ.

## 3. පැරණි v1.1.1 Test / Admin ගිණුම් සංක්‍රමණය (Migration Guide)

- පැරණි Firebase Auth ගිණුම් සහ `officers` Collection දත්ත කිසිවක් මකා නොදැමේ.
- නව `firestore.rules` යෙදවීමට පෙර/පසු පවතින Admin ගිණුම සඳහා:
  1. පවතින Admin ගිණුමේ **UID** සඳහා `adminUsers/{UID}` ලේඛනය `{ role: "admin", active: true }` ලෙස සාදන්න.
  2. පවතින Email/Password ගිණුම Email Verified වී නොමැති නම් App එකේ Login වීමේදී පෙන්වන **Email Verification** තිරයෙන් "සත්‍යාපන Email නැවත යවන්න" ඔබා විද්‍යුත් තැපෑල සත්‍යාපනය කරන්න.
  3. පැරණි `userAccess` Collection එක තවදුරටත් භාවිත නොවන අතර නව Rules මඟින් එය ආරක්ෂිතව අගුළු දමා ඇත.
