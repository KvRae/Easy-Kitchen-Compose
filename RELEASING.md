# Releasing

Merging `develop` into `main` runs `.github/workflows/ci.yml`, which:

1. checks that `versionName` and `versionCode` in `app/build.gradle.kts` are new (also checked on the pull request),
2. builds a signed APK and AAB and publishes them as the GitHub Release `v<versionName>`,
3. uploads the same APK to Huawei AppGallery as a **draft**. Nothing is sent for review: check the draft, add the
   "What's new" text and submit it in AppGallery Connect.

If only the AppGallery job fails, use **Re-run failed jobs**: the GitHub Release is not built again.

## One-time setup

Create the app (`com.kvrae.easykitchen`) in AppGallery Connect; the upload can't create it. Then, under
**Users and permissions > API key > Connect API**, create an API client with **Project** set to **N/A** and a role
that can manage apps.

Add these secrets to the `production` environment (each command asks for the value):

```bash
base64 -w0 path/to/release.jks | gh secret set RELEASE_KEYSTORE_BASE64 --env production
gh secret set RELEASE_KEYSTORE_PASSWORD --env production
gh secret set RELEASE_KEY_ALIAS --env production
gh secret set RELEASE_KEY_PASSWORD --env production
gh secret set API_KEY --env production            # Gemini key
gh secret set AGC_CLIENT_ID --env production
gh secret set AGC_CLIENT_SECRET --env production
```

- Keep a backup of the keystore. Without it, installed apps can't be updated.
- Google Sign-In needs the release key's SHA-1 registered for the Android OAuth client in Google Cloud.
- `API_KEY` ends up inside the published app, where it can be extracted. Restrict it to the Gemini API and set a quota.
