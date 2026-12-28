# FetchUp

A complete, native Android GitHub Release Fetcher, Smart APK Detector, and Download Manager built from scratch with **Kotlin** and **Jetpack Compose**.

## Highlights

- **iOS-Inspired Interface** — Refined grouped-inset cards, smooth animations, spring transitions, and Light / Dark / System themes.
- **Floating Frosted-Glass Navigation Bar** — Custom pill-shaped translucent bottom navigation bar floating above the bottom screen edge with a spring-animated active-tab capsule and live badges (`Home`, `Downloads`, `Settings`).
- **GitHub Release Fetcher** — Accepts full GitHub URLs, release tag URLs, SSH URLs, Android Share Sheet links, or `owner/repo` shorthand.
- **Smart Asset Detection** — Reads device ABIs (`Build.SUPPORTED_ABIS`) and Android version to rank and spotlight the best matching APK (`ARM64`, `ARM`, `x86_64`, `x86`, `Universal`), while still listing all release files with type badges and filter chips.
- **Background Download Manager** — Powered by OkHttp + a foreground `dataSync` service with HTTP `Range` pause/resume, live speed & ETA, cancel/retry, concurrent download queue, Room persistence, and notification controls.
- **Built-in Self-Update System** — Automatically and manually checks `Tombytee/FetchUp-Droid` Releases, shows changelogs, downloads updates with live progress, verifies SHA-256 checksums (rejecting and deleting corrupted downloads), and launches Android's package installer.
- **Storage & Preferences** — Live storage breakdown, partial file cleanup, release history cache, Wi-Fi-only toggle, concurrency controls, and pre-release toggle.

## Application Identity

- **Application ID**: `com.tombytee.fetchup`
- **Minimum SDK**: Android 8.0 (API 26)
- **Target / Compile SDK**: Android 15 (API 35)
- **Official Repository**: `Tombytee/FetchUp-Droid`

## Release Signing Setup (GitHub Secrets)

No keystore files or passwords are ever committed to this repository. To lock one permanent signing identity across all future releases (required by Android for seamless in-app updates), generate a release keystore locally and store its credentials as GitHub Secrets:

```bash
keytool -genkeypair -v \
  -keystore fetchup-release.jks \
  -alias fetchup \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

Then configure these four repository secrets in **Settings → Secrets and variables → Actions** (or via `gh secret set`):

| Secret Name | Value |
| --- | --- |
| `KEYSTORE_BASE64` | Output of `base64 -w0 fetchup-release.jks` |
| `KEYSTORE_PASSWORD` | Your keystore password |
| `KEY_ALIAS` | Your key alias (e.g. `fetchup`) |
| `KEY_PASSWORD` | Your key password |

> Keep a secure offline backup of `fetchup-release.jks` and its passwords. If these secrets are not yet configured, GitHub Actions emits a warning and falls back to the debug keystore so builds remain testable.

## Building & Releasing

### Triggering a Release
Push a version tag matching `v*`:

```bash
git tag v1.0.0
git push origin v1.0.0
```

Or trigger **Build, Sign & Release FetchUp** manually from the GitHub **Actions** tab with `publish_release` enabled.

### Local Commands
```bash
./gradlew testDebugUnitTest
./gradlew assembleRelease
```

## Project Structure

```
app/src/main/java/com/tombytee/fetchup/
├── data/          # GitHub API client, URL parser, Room database, DataStore preferences
├── domain/        # Smart APK classifier, semver comparator, SHA-256 verifier, device info
├── download/      # Foreground download engine, notifications, FileProvider APK installer
├── updater/       # Self-update checker against Tombytee/FetchUp-Droid releases
└── ui/            # iOS-inspired theme, floating glass nav bar, Home/Release/Downloads/Settings screens
```
