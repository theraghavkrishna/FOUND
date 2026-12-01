# FOUND — Release & APK Signing Process

## Versioning
Semantic versioning (`MAJOR.MINOR.PATCH`):
- `0.1.0-alpha` — MVP Hardware Reality Lab + Core Protection + Recovery Engine + Web Portal

## Signing Security Rules
1. **Never** commit `.jks`, `.keystore`, or `keystore.properties` to GitHub.
2. Release builds use a persistent upload/release keystore stored locally outside the repo and backed up securely, or GitHub Actions Secrets (`ANDROID_KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) for CI releases.
3. Every published APK is accompanied by:
   - Version & build number (`versionCode`, `versionName`)
   - Exact file size in MB
   - SHA-256 checksum (`certutil -hashfile <apk> SHA256` / `sha256sum`)
   - Minimum Android version (`Android 8.0 / API 26`, target `API 35`)
   - Release notes & known hardware compatibility notes.
