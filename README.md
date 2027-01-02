<div align="center">

<h1>FetchUp</h1>

<p><strong>A sleek, iOS-inspired native Android GitHub Release Fetcher, Smart APK Detector &amp; Download Manager.</strong></p>

<p>Built from scratch with <strong>Kotlin</strong> &amp; <strong>Jetpack Compose</strong> — featuring a liquid frosted-glass floating bottom navigation bar, smart architecture ranking, resumable background downloads, and SHA-256 verified self-updates.</p>

<p>
  <a href="https://github.com/Tombytee/FetchUp-Droid/releases/latest">
    <img src="https://img.shields.io/github/v/release/Tombytee/FetchUp-Droid?style=for-the-badge&color=007AFF&label=Release" alt="Latest Release" />
  </a>
  <a href="https://github.com/Tombytee/FetchUp-Droid/actions/workflows/build.yml">
    <img src="https://img.shields.io/github/actions/workflow/status/Tombytee/FetchUp-Droid/build.yml?branch=main&style=for-the-badge&label=Build" alt="Build Status" />
  </a>
  <img src="https://img.shields.io/badge/Android-8.0%20–%2015-30D158?style=for-the-badge&logo=android&logoColor=white" alt="Android 8.0 to 15" />
  <img src="https://img.shields.io/badge/Kotlin-2.0.21-5856D6?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin 2.0.21" />
  <img src="https://img.shields.io/badge/Compose-Material%203-0A84FF?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
</p>

<p>
  <a href="https://github.com/Tombytee/FetchUp-Droid/releases/latest"><strong>⬇ Download Latest APK</strong></a>
  &nbsp;·&nbsp;
  <a href="https://github.com/Tombytee/FetchUp-Droid/releases">All Releases</a>
  &nbsp;·&nbsp;
  <a href="https://github.com/Tombytee/FetchUp-Droid/actions">GitHub Actions</a>
  &nbsp;·&nbsp;
  <a href="https://github.com/Tombytee/FetchUp-Droid/issues">Report Issue</a>
</p>

</div>

---

## ✨ Features

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>🧊 Liquid Glass Interface</h3>
      <ul>
        <li>Custom pill-shaped <strong>frosted-glass floating bottom navigation bar</strong> with asymmetric spring active-tab indicator, soft fade scrim &amp; live badges.</li>
        <li><strong>Light</strong>, true OLED <strong>Dark</strong>, and <strong>System</strong> themes with a sliding spring segmented picker.</li>
        <li>Bundled <strong>Plus Jakarta Sans</strong> &amp; <strong>JetBrains Mono</strong> typography with tabular numerals for zero-jitter live progress.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🎯 Smart GitHub Release Fetcher</h3>
      <ul>
        <li>Accepts full GitHub URLs, release tag links, SSH URLs, <strong>Android Share Sheet</strong> links, or <code>owner/repo</code> shorthand.</li>
        <li>Auto-detects device ABIs &amp; Android API level to spotlight the best APK (<code>ARM64</code>, <code>ARM32</code>, <code>x86_64</code>, <code>x86</code>, <code>Universal</code>).</li>
        <li>Displays <strong>all</strong> release assets with file-type badges, filters, version switcher &amp; Markdown release notes.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>⚡ Background Download Manager</h3>
      <ul>
        <li>Foreground <code>dataSync</code> service powered by OkHttp with true HTTP <code>Range</code> <strong>pause &amp; resume</strong>, cancel, and retry.</li>
        <li>Live smoothed speed, ETA, concurrent download queue (1–5), Wi-Fi-only toggle &amp; notification controls.</li>
        <li>Persistent <strong>Room</strong> state, collision-safe filenames &amp; built-in <code>FileProvider</code> APK installer.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🛡️ Verified Self-Update System</h3>
      <ul>
        <li>Automatically &amp; manually checks <code>Tombytee/FetchUp-Droid</code> Releases with changelog preview.</li>
        <li>Strict streaming <strong>SHA-256 verification</strong> — corrupted downloads are immediately rejected and deleted.</li>
        <li>Pre-install <strong>signing certificate</strong>, package ID &amp; <code>versionCode</code> compatibility checks to prevent upgrade conflicts.</li>
      </ul>
    </td>
  </tr>
</table>

### Additional Highlights
- **Recent Repositories** — Quick access with pin/unpin support and relative timestamps.
- **Offline Release History** — Previously fetched releases cached locally in Room.
- **Storage Dashboard** — Multi-color storage breakdown (APKs, partial files, system free space) with one-tap cleanup.
- **Signing Transparency** — Installed signing key SHA-256 fingerprint displayed directly in `Settings → About` (tap to copy).
- **Polished UX** — Preserved scroll position across tabs, tap-to-scroll-top, floating frosted-glass toast notifications, shimmer skeletons, and proper empty/error states.

---

## 📦 Download & Verification

Download the latest universal APK from **[GitHub Releases](https://github.com/Tombytee/FetchUp-Droid/releases/latest)**:

| Property | Value |
| --- | --- |
| **Application ID** | `com.tombytee.fetchup` |
| **Latest Release** | `v1.2.0` (`versionCode` `10200`) |
| **APK Variant** | Universal (`ARM64`, `ARM32`, `x86`, `x86_64`) |
| **Signing Schemes** | APK Signature Scheme `v2` &amp; `v3` |
| **Signer DN** | `CN=FetchUp, OU=Android, O=Tombytee, L=India, C=IN` |
| **Signing Cert SHA-256** | `6ce24da56b54b3186b8943275e89c2a48d754da101724be1c4506a5d93f34393` |

Every GitHub Release includes:
- `FetchUp-v<version>-universal.apk`
- `FetchUp-v<version>-universal.apk.sha256`
- `SHA256SUMS.txt`

> [!TIP]
> You can verify the downloaded APK locally before installing:
> ```bash
> sha256sum -c SHA256SUMS.txt
> ```
> Releases signed with the permanent repository key above install seamlessly over existing installations with zero data loss.

---

## 🛠️ Tech Stack

| Category | Technology |
| --- | --- |
| **Language** | Kotlin `2.0.21` |
| **UI Toolkit** | Jetpack Compose (BOM `2024.12.01`, Material 3) |
| **Typography** | Plus Jakarta Sans &amp; JetBrains Mono (bundled static TTFs) |
| **Networking** | OkHttp `4.12.0` · Kotlinx Serialization JSON `1.7.3` |
| **Persistence** | Room `2.6.1` (KSP) · DataStore Preferences `1.1.1` |
| **Images** | Coil Compose `2.7.0` |
| **SDK Targets** | `minSdk 26` (Android 8.0) · `targetSdk 35` (Android 15) |
| **Testing** | JUnit 4 · Kotlinx Coroutines Test |
| **CI/CD** | GitHub Actions (test, build, sign, verify, checksum &amp; release) |

---

## 📁 Project Structure

```text
FetchUp-Droid/
├── .github/workflows/
│   └── build.yml               # Automated test, sign, checksum & GitHub Release pipeline
└── app/src/
    ├── main/
    │   ├── java/com/tombytee/fetchup/
    │   │   ├── data/
    │   │   │   ├── api/        # GitHub API client, DTOs & flexible repo URL parser
    │   │   │   ├── local/      # Room database, entities, DAOs & DataStore preferences
    │   │   │   └── repository/ # Release fetching & offline history cache
    │   │   ├── domain/         # Smart ABI classifier, semver, SHA-256 & update compat checker
    │   │   ├── download/       # Foreground download engine, notifications & APK installer
    │   │   ├── updater/        # Built-in FetchUp-Droid self-update manager
    │   │   └── ui/             # Theme, fonts, liquid glass nav bar, components & screens
    │   └── res/
    │       ├── font/           # Bundled Plus Jakarta Sans & JetBrains Mono TTFs
    │       ├── drawable/       # Adaptive launcher & notification vector icons
    │       └── xml/            # FileProvider paths & backup rules
    └── test/                   # Unit tests for parser, classifier, semver, checksum & certs
```

---

## 🚀 Building & Automated Releases

### Local Build
```bash
./gradlew testDebugUnitTest
./gradlew assembleRelease
```

### GitHub Actions Release Pipeline
The workflow in [`.github/workflows/build.yml`](.github/workflows/build.yml) automatically:
1. Runs all unit tests (`testDebugUnitTest`).
2. Builds an R8-minified, resource-shrunk release APK.
3. Signs releases using repository secrets (`v2`/`v3` signing) — **strictly refusing** to publish tagged releases if signing secrets are missing.
4. Verifies the signature with `apksigner` and generates `SHA256SUMS.txt` + `.sha256` files.
5. Publishes the APK, checksums, and certificate fingerprint directly to GitHub Releases.

To cut a new release, push a version tag:
```bash
git tag v1.2.1
git push origin v1.2.1
```

#### Required Repository Secrets
Configured under **Settings → Secrets and variables → Actions** (no keystores or passwords are ever committed to this repository):

| Secret | Description |
| --- | --- |
| `KEYSTORE_BASE64` | Base64-encoded release `.jks` keystore |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Key alias inside the keystore |
| `KEY_PASSWORD` | Private key password |

---

<div align="center">
  <p>Made with Kotlin &amp; Jetpack Compose for Android · <a href="https://github.com/Tombytee/FetchUp-Droid">Tombytee/FetchUp-Droid</a></p>
</div>
