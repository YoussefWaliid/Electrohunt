# ElectroHunt — Automated Release Signing & GitHub Actions

`.github/workflows/build_release.yml` automatically handles APK signing and GitHub Release publishing using `ubuntu-latest`'s pre-installed Android SDK and JDK 17.

## How Zero-Manual Signing Works
1. `app/build.gradle.kts` signs `release` builds using `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`, and `keyAlias = "upload"`.
2. On workflow run:
   - If `KEYSTORE_BASE64` already exists in GitHub Secrets, it decodes it to `my-upload-key.jks`.
   - If `KEYSTORE_BASE64` does not exist yet, the workflow generates `my-upload-key.jks` automatically with `keytool` (`alias: upload`, default password `electrohunt_release_key`) and attempts to save `KEYSTORE_BASE64` via `gh secret set`.
3. **Important GitHub Note:** GitHub restricts the default `GITHUB_TOKEN` from creating/updating repository Secrets (`HTTP 403`). To allow the workflow to save `KEYSTORE_BASE64` automatically on the first run, create one GitHub Personal Access Token (with `Secrets: Read & write`) and add it as `REPO_SECRETS_TOKEN` in **Settings → Secrets and variables → Actions**.

## In-App Auto-Updater Setup
In the app, open **Settings → In-App Auto-Updater** and set your **GitHub Owner** and **GitHub Repository** name.
