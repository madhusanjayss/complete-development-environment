# Google Drive Cloud Backup Setup Guide

Life Progress uses official **Google Play Services Authorization (`Identity.getAuthorizationClient`)**, **Jetpack Credential Manager**, and the **Google Drive REST API v3** with least-privilege scopes. No OAuth client secrets are ever embedded in the Android APK.

## 1. Enable the Google Drive API
1. Open [Google Cloud Console](https://console.cloud.google.com/) and select or create a project.
2. Navigate to **APIs & Services → Library**.
3. Search for **Google Drive API** and click **Enable**.

## 2. Configure the OAuth Consent Screen
1. Go to **Google Auth Platform → Branding / Audience** (or **OAuth consent screen**).
2. Set App Name: **Life Progress**.
3. Under **Data Access / Scopes**, add:
   - `openid`
   - `email`
   - `profile`
   - `https://www.googleapis.com/auth/drive.appdata` (Private hidden App Data folder — default)
   - `https://www.googleapis.com/auth/drive.file` (Optional visible `Life Progress Backups` folder)
4. While in Testing mode, add your Google account email(s) under **Test users**.

## 3. Create an Android OAuth 2.0 Client ID
1. Go to **Google Auth Platform → Clients → Create Client**.
2. Application type: **Android**.
3. **Package name**:
   ```text
   com.aistudio.lifeprogress.qvnxkr
   ```
4. **SHA-1 certificate fingerprint**:
   Run this locally on your keystore (for debug builds, use `debug.keystore`; for release builds, add your Play App Signing SHA-1 as well):
   ```bash
   keytool -list -v -keystore app/debug.keystore -alias androiddebugkey -storepass android -keypass android
   ```
5. Save the Android OAuth client. Google Play Services validates the package name + signing SHA-1 automatically—no client secret is shipped in the app.

## 4. Optional Web Client ID (AI Studio Secrets)
If you also want Credential Manager ID tokens, create a **Web application** OAuth Client ID in the same Google Cloud project and enter its client ID into the **Secrets panel in AI Studio** under:
```text
GOOGLE_WEB_CLIENT_ID
```

## 5. Security & Storage Architecture
- **Tokens**: Access tokens are obtained on-demand in memory via `Identity.getAuthorizationClient` and are never written to DataStore or disk.
- **Encryption**: Cloud backups are encrypted locally with **AES-256-GCM** using a key derived from the user's Recovery Passphrase via **PBKDF2-HMAC-SHA256** (120,000 iterations, unique random 16-byte salt & 12-byte IV, authenticated header AAD).
- **Local Passphrase Storage**: If the user opts to remember their passphrase for automatic WorkManager backups, it is wrapped using a hardware-backed **AndroidKeyStore** AES-256-GCM key before storage.
- **Atomic Restore**: Every restore verifies checksums & decryption before mutating Room, creates a temporary safety snapshot inside private `cacheDir`, executes inside a single SQLite transaction, and automatically rolls back on error.
