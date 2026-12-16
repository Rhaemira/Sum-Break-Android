# Sum Break

A tactical zero-gravity number-merge puzzle game for Android built with **Kotlin**, **Jetpack Compose**, **Material 3**, and an **Explicitly Replicated Workers** parallel solver engine.

## Gameplay

- **Merge Adjacent Equals:** Drag or tap a tile onto an orthogonally adjacent tile (Up, Down, Left, or Right) with the exact same number to fuse them into their sum (`1+1 → 2`, `2+2 → 4`, etc.).
- **Zero-Gravity Void Barriers:** Merging leaves a permanent empty void behind on the source square while keeping the sum on the target square. Plan ahead so you never split remaining tiles into disconnected islands.
- **Wildcard `×2` Tiles:** Special multiplier tiles merge with any adjacent numbered tile in either direction to double its value instantly.
- **Game Modes:**
  - **Campaign:** 24 handcrafted boards across 4 themed worlds with 1–3 star mastery ratings.
  - **Daily Challenge:** Deterministic daily `5×5` puzzle shared by date with daily streak tracking.
  - **Endless Arcade:** Procedural solver-verified puzzle generator with configurable grid dimensions, difficulty, and wildcard toggles.

## Explicitly Replicated Workers Solver

Sum Break includes a configurable pool of **explicitly replicated coroutine workers** (`ReplicatedWorkerPool`) competing concurrently on a shared search frontier with lock-free visited-state pruning and algebraic dead-end detection:

- **Smart Hints:** Computes the next winning move or tells you exactly how many moves to rewind if your board hit a dead end.
- **Full Solution Playback:** Step forward/backward or auto-play (`1×` / `2×`) through a verified winning sequence.
- **Live Worker Inspector:** Inspect per-worker state throughput, queue depth, elapsed time, and adjust active worker count (`1–8` workers).

## Android System Integrations

- **Live Activities (Android 16 Live Updates):** Progress-centric ongoing notifications powered by `Notification.ProgressStyle` on Android 16+ (with `NotificationCompat` fallback on older Android versions) displaying remaining tiles, merge progress segments, worker scan status, elapsed chronometer, and a one-tap **Unpin** action.
- **Home Screen Widget:** Resizable `4×2` widget displaying your daily streak, campaign star count, active board progress, and deep-link buttons to launch directly into Daily Challenge, Endless mode, or resume your current board.
- **Synthesized Audio & Haptics:** Real-time 16-bit PCM musical chimes (`AudioTrack`) and tactile haptics for tile pickup, snap, combo merges, hints, and victory fanfares.
- **Cloud Sync & Auth:** Google Sign-In via Jetpack Credential Manager with Firestore persistence for campaign stars, stats, and daily streaks.

## Tech Stack

- **UI:** Jetpack Compose, Material 3, Navigation Compose, Edge-to-Edge WindowInsets
- **Architecture:** MVVM with `StateFlow` & Coroutines, DataStore Preferences
- **Backend:** Firebase Authentication (Google Sign-In via Credential Manager) & Cloud Firestore
- **Testing:** JUnit 4, Kotlin Coroutines Test, Robolectric (API 36), and Firestore Security Rules unit tests

## Building Locally

### Prerequisites
- Android Studio / JDK 21
- Android SDK Platform `36.1` (`compileSdk 36`, `minorApiLevel = 1`) and Build Tools `36.0.0`

### Commands

```bash
# Restore debug keystore (if not already present)
base64 -d debug.keystore.base64 > debug.keystore

# Prepare .env from template
cp .env.example .env

# Run unit & Robolectric tests
./gradlew :app:testDebugUnitTest

# Build Debug APK
./gradlew :app:assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## GitHub Actions CI & APK Artifacts

The workflow at `.github/workflows/build-apk.yml` automatically runs on pushes, pull requests, version tags (`v*`), and manual `workflow_dispatch`:

1. Sets up JDK 21, Android SDK `platforms;android-36`, `platforms;android-36.1`, `build-tools;36.0.0`, and Gradle.
2. Runs `:app:compileDebugKotlin` and `:app:testDebugUnitTest` (verifying all 24 campaign boards, daily/endless puzzle generation, Live Activity progress math, and widget state persistence).
3. Builds `:app:assembleDebug`, uploads **`SumBreak-debug-apk`** as a workflow artifact, and attaches `SumBreak-debug.apk` directly to the **`latest`** GitHub Release (or versioned `v*` tag releases).

### Required Secrets for Firebase Auth & Cloud Sync

Because `app/google-services.json` and `debug.keystore` are excluded when syncing to public repositories, add these repository secrets in **GitHub Settings → Secrets and variables → Actions**:

- `GOOGLE_SERVICES_JSON`: Full JSON contents of `app/google-services.json` (enables Firebase Auth & Firestore in GitHub-built APKs)
- `DEBUG_KEYSTORE_BASE64`: Base64-encoded contents of `debug.keystore.base64` (keeps the SHA-1 signing fingerprint matched to Firebase for Google Sign-In)

### Optional Release APK Signing

To also build signed release APKs on `workflow_dispatch` (`build_variant: both`) or `v*` tag releases, add the following repository secrets in GitHub Settings → Secrets and variables → Actions:

- `KEYSTORE_BASE64`: Base64-encoded `.jks` keystore (`keyAlias` must be `upload`)
- `STORE_PASSWORD`: Keystore password
- `KEY_PASSWORD`: Key password
