# ElectroCompare Egypt — Consistent Release Signing & GitHub Actions Setup

To ensure every over-the-air (OTA) APK update from GitHub Releases installs seamlessly over the previous version without uninstalling or losing your saved BOM and search history, all releases must be signed with the exact same keystore (`alias: upload`).

## 1. Generate the Keystore Once (Local Machine)
Run:
```bash
keytool -genkeypair -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
```

## 2. Encode the Keystore to Base64
- **Linux / macOS:**
  ```bash
  base64 -w 0 my-upload-key.jks > keystore.b64.txt
  ```
- **Windows (PowerShell):**
  ```powershell
  [Convert]::ToBase64String([IO.File]::ReadAllBytes("my-upload-key.jks")) | Set-Content keystore.b64.txt
  ```

## 3. Add GitHub Repository Secrets
In your GitHub repository go to **Settings → Secrets and variables → Actions → New repository secret** and add:
1. `KEYSTORE_BASE64`: Contents of `keystore.b64.txt`
2. `KEYSTORE_PASSWORD`: The keystore password you entered
3. `KEY_PASSWORD`: The key password you entered for alias `upload`

## 4. Configure In-App Updater Target
In the app, open **Settings → In-App Auto-Updater** and set your **GitHub Owner** and **GitHub Repository** name. When you bump `versionCode` / `versionName` in `app/build.gradle.kts` and push to `main` (or push a `v1.0.1` tag), GitHub Actions builds `app-release.apk` and the app automatically detects and installs it in-place.
