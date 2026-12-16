# පරිශීලක ප්‍රවේශ පාලන මාර්ගෝපදේශය (USER_ACCESS_GUIDE_SI.md — v1.3.0)

## 1. ස්වයංක්‍රීය USER ප්‍රවේශය (v1.2.0+)
- **Google Sign-In:** Credential Manager මඟින් පිවිසෙන සියලුම පරිශීලකයින්ට Email Verification Loop එකකින් තොරව ක්ෂණික `USER` ප්‍රවේශය හිමිවේ.
- **Email/Password Registration:** නව ගිණුමක් සාදා Email Verification සබැඳිය Click කළ පසු App එක විවෘත කළ විට හෝ "මම Email සත්‍යාපනය කළා" ඔබා ක්ෂණිකව `USER` ප්‍රවේශය ලබා ගත හැක. (පෙර සත්‍යාපනය කළ ගිණුම් නැවත verification ඉල්ලන්නේ නැත.)
- **Anonymous පිවිසුම්:** සම්පූර්ණයෙන්ම තහනම්ය.

## 2. USER සහ ADMIN භූමිකා වෙනස්කම්
- **USER (සාමාන්‍ය පරිශීලක):**
  - `officers` නිලධාරී නාමාවලිය සෙවීම, කියවීම, ඇමතුම් (`ACTION_DIAL`) සහ SMS (`ACTION_SENDTO`) යැවීම.
  - `Registered Users` පිටුව හරහා කැමැත්ත ලබා දුන් සෙසු පරිශීලකයින්ගේ නම සහ දුරකථන අංකය බැලීම හා ඇමතීම.
  - තම පැතිකඩ (`displayName`, `mobileNumber`, පොදු නාමාවලි කැමැත්ත `OFF/ON`, භාෂාව `සිංහල/English`) පාලනය කිරීම.
  - සාමාන්‍ය `USER` හට Firebase UID නොපෙන්වන අතර Contact Add/Edit/CSV Import කළ නොහැක.
- **ADMIN (පරිපාලක):**
  - සියලුම `USER` පහසුකම් + නව සම්බන්ධතා එකතු කිරීම, සංස්කරණය කිරීම, CSV Import, Admin Dashboard, සහ `Admin Reference UID` බැලීම.
  - Admin භූමිකාව Firebase Console -> `adminUsers/{UID}` (`role: "admin"`, `active: true`) හරහා පමණක් ලබා දිය යුතුය.

## 3. Contact Delete කිරීම
App එක තුළ කිසිදු Contact Delete බොත්තමක් හෝ Security Rule අවසරයක් නොමැත (`allow delete: if false`). වැරදි Contact එකක් ඉවත් කිරීමට අවශ්‍ය නම් Firebase Console -> Firestore -> `officers` තුළින් පමණක් Delete කළ යුතුය.
