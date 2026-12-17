# Kegalle Police Contacts v1.4.0 – Windows Validation Report

**Version:** 1.4.0
**versionCode:** 7
**Package:** lk.police.kegallecontacts
**Validation date:** 2026-12-17 10:21:34
**Evidence folder:** v1.4.0_validation_20261217_100414

## Windows validation results

| Check | Result |
|---|---|
| :app:testDebugUnitTest | PASS |
| Total Gradle test cases | 55 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| :app:assembleDebug | PASS |
| Debug APK created | YES |
- Debug APK SHA-256: A0C8CBEE5D2A1A0BE806808372C6233EA964FE01F51D5E38A806A12A73A37534

## Environment

- Java: 21 (Temurin)
- Android SDK Platform: API 37.0 (platforms;android-37.0)
- Android Build Tools: 36.0.0
- Android Gradle Plugin: 9.1.1
- Gradle Wrapper: 9.3.1
- minSdk: 24
- targetSdk: 37
- compileSdk: 37

## Limitations

- The Debug APK is not the signed production Release APK.
- Physical device / emulator UI testing is not covered by this Windows validation log.
- Live Firebase authentication and Firestore behavior must still be verified on a device.
- The official release workflow must build the signed APK and verify the existing production signing certificate before release publication.

## Protected items

- Existing production signing key and GitHub signing secrets were not read or changed.
- irestore.rules was checked against the current v1.3.0 GitHub file and must remain byte-identical.
- No Firebase deployment was performed.
- The GitHub Actions workflow will run the signed Release build after the v1.4.0 tag is pushed.