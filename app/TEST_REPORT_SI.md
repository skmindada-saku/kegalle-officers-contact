# කෑගල්ල පොලිස් නිලධාරී සම්බන්ධතා — v1.4.1 පරීක්ෂණ වාර්තාව (Test Report)

**යෙදුම (App):** Kegalle Police Contacts
**අනුවාදය (Version):** `v1.4.1` (VersionCode: `8`)
**දිනය:** 2026 දෙසැම්බර් 17

---

## 1. පරීක්ෂණ සාරාංශය (Test Summary)
* **මුළු Unit සහ Robolectric පරීක්ෂණ:** 60
* **සාර්ථකයි (Passed):** 60
* **අසාර්ථකයි (Failed):** 0
* **අත්හිටුවූ (Skipped):** 0
* **බිල්ඩ් තත්ත්වය (Build Status):** `BUILD SUCCESSFUL` (Debug APK සහ Unit Tests සාර්ථකයි)

---

## 2. පරීක්ෂණ කාණ්ඩ (Test Suites & Coverage)
1. **GitHub Update & PackageInstaller Tests (`GitHubUpdateTest`, `V141FeaturesTest`):**
   - GitHub Release JSON parsing, semantic version comparison (v1.4.1 > v1.4.0).
   - APK package name, version downgrade prevention, signature matching (`BE2751D73D809A1B9B96678E7991CE352371EF38EB823BFF37ED5054F7A2C158`), and SHA-256 checksum verification.
   - `PackageInstaller` self-update session parameters (`MODE_FULL_INSTALL`, `USER_ACTION_NOT_REQUIRED`), status intent parsing, and safe fallback logic.
2. **Profile & Session Continuity Tests (`V141FeaturesTest`, `ExampleRobolectricTest`):**
   - `ProfileResolutionPolicy` and `SharedPreferencesProfileCacheStore` offline/cached fallback handling.
   - Prevention of unintended profile overwrites and missing mobile prompts during network errors.
3. **Admin & Directory Security Tests (`ExampleRobolectricTest`):**
   - Role-based UI visibility (ADMIN vs USER), zero delete UI guarantee, and secure UID handling.
4. **Localization & Localization Integrity Tests (`LanguageLocalizationTest`):**
   - Complete Sinhala and English string completeness across all 330+ string resources.
