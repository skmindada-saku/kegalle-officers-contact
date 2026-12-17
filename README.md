# Kegalle Police Contacts – Android Application

Native Android application for the Kegalle Police officer contact directory.

## v1.4.0 update candidate

- Application ID: `lk.police.kegallecontacts`
- Namespace: `com.example`
- Version name: `1.4.0`
- Version code: `7`
- Minimum Android: API 24 (Android 7.0)
- Compile / target SDK: API 37 (Android 17)
- Technology: Kotlin, Jetpack Compose, Material 3, Firebase Authentication and Cloud Firestore

This ZIP is a **source update candidate**, not a published release. Build and device testing must be completed before publication.

## Open and validate

1. Install a compatible Android Studio version, JDK 17 or newer, Android SDK Platform 37 and Android SDK Build Tools 37.0.0.
2. Extract this ZIP into a new working folder. Do not overwrite the existing production source folder.
3. Keep private configuration outside source control. Do not add `.env`, `local.properties`, `google-services.json`, signing keystores or passwords to this ZIP.
4. Follow `V1.4.0_WINDOWS_VALIDATION_SI.md` and run `tools/Prepare-v1.4.0-Validation.ps1` for local unit tests and a debug APK build.
5. Test the debug APK on representative Android devices before considering a release.

## Release safety

- Do not regenerate or replace the existing production release keystore.
- Do not run `tools/Publish-GitHub-Release.ps1` until the source, tests, APK signature and device behavior have been reviewed and the user explicitly approves publishing.
- Do not deploy Firestore rules or modify production Firebase data as part of this update unless separately reviewed and approved.
- The existing GitHub release workflow runs only when a version tag is pushed. No push or tag is made by the validation script.
