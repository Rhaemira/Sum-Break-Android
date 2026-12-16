# Sum Break

Sum Break is a tactical zero-gravity number-merge puzzle game for Android, built with Kotlin, Jetpack Compose, and Material 3. Its hint, dead-end recovery, and solution-playback systems are powered by a parallel state-space search engine using **Explicitly Replicated Workers** (`ReplicatedWorkerPool`), paired with Android 16 Live Updates, a Home Screen widget, real-time PCM audio synthesis, and Firebase cloud persistence.

---

## Core Mechanics

- **Orthogonal Equal Merges:** Drag or tap a numbered tile onto an orthogonally adjacent tile (Up, Down, Left, Right) of identical value to fuse them into their sum (`1 + 1 → 2`, `2 + 2 → 4`, `4 + 4 → 8`).
- **Permanent Void Barriers:** Merging vacates the source coordinate into a non-traversable void rather than collapsing or sliding rows. Partitioning remaining tiles into isolated components creates an unsolvable state.
- **Wildcard `×2` Multipliers:** Wildcard tiles can merge with any orthogonally adjacent positive tile (in either direction) to double its value.
- **Game Modes:**
  - **Campaign:** 24 handcrafted puzzles across 4 worlds (`Origin Grid`, `Void Mechanics`, `Multiplier Lab`, `Zero-G Masters`) with par-move 1–3 star evaluation.
  - **Daily Challenge:** Deterministic daily `5×5` puzzle keyed by `YYYY-MM-DD` with consecutive-day streak tracking.
  - **Endless Arcade:** On-device procedural generator (`PuzzleGenerator`) supporting `3×3` through `6×6` grids, configurable density/complexity tiers, and optional `×2` wildcards—every board is solver-verified before presentation.

---

## Architecture & Module Layout

The application follows an MVVM architecture driven by unidirectional `StateFlow` updates and Kotlin Coroutines.

```text
app/src/main/java/com/example/
├── MainActivity.kt              # Edge-to-edge host, Credential Manager flow, adaptive nav
├── LaunchContract.kt            # Deep-link & widget/notification intent contracts
├── audio/
│   └── SoundEffectsManager.kt   # 44.1 kHz 16-bit PCM synthesizer (AudioTrack)
├── auth/
│   └── AuthScreen.kt            # Google Sign-In UI & local session cleanup
├── data/
│   ├── FirestoreModels.kt       # Firestore document schemas
│   ├── FirestoreErrorHandler.kt # User-facing error mapping
│   ├── SettingsRepository.kt    # DataStore preferences (themes, worker count, audio/haptics)
│   └── SumBreakRepository.kt    # Cloud Firestore CRUD, server-verified profile & cascade delete
├── engine/
│   ├── GameModels.kt            # Immutable board state, bit/array encoding, move rules
│   ├── LevelCatalog.kt          # 24 campaign boards & metadata
│   ├── PuzzleGenerator.kt       # Reverse-split procedural board generator
│   └── ReplicatedWorkerPool.kt  # Parallel coroutine solver & dead-end analyzer
├── live/
│   ├── LiveActivityManager.kt   # Android 16 Notification.ProgressStyle + Compat fallback
│   └── LiveActivityDismissReceiver.kt
├── ui/
│   ├── components/              # Interactive board, Worker Inspector sheet, dialogs
│   ├── screens/                 # Home, Endless, Game, Stats, Settings
│   └── theme/                   # Material 3 theming (Obsidian, Frost, Twilight, Graphite)
├── viewmodel/
│   └── SumBreakViewModel.kt     # Game loop, undo/rewind stack, solver orchestration
└── widget/
    ├── SumBreakWidgetProvider.kt# 4×2 AppWidgetProvider with deep-link actions
    └── WidgetStateStore.kt      # SharedPreferences snapshot store
```

---

## Explicitly Replicated Workers Solver

Rather than running single-threaded recursion on the main thread, `ReplicatedWorkerPool` launches `N` replicated worker coroutines (`1–8`, configurable in Settings and the live inspector) on `Dispatchers.Default`:

- **Shared Search Frontier:** Workers consume subtrees from an unbounded `Channel<SearchNode>` while splitting unexplored branches back onto the queue so idle workers immediately pick up work.
- **Lock-Free Visited Deduplication:** Board configurations are hashed with 64-bit FNV-1a and stored in `ConcurrentHashMap.newKeySet<Long>()` to eliminate redundant state expansions across workers.
- **Zero-Allocation Structural Pruning:**
  - `hasDisconnectedIslands()` performs a bitwise BFS reachability check to discard states where active tiles split into multiple disconnected components.
  - `hasParityOrMinimumDeadEnd()` checks algebraic odd-factor / power-of-2 compatibility (`maxOddBase * 2^k`), pruning mathematically unreachable boards before expansion.
- **Dead-End Rewind & Telemetry:** `evaluateHint()` detects unsolvable current states and walks backward through the player's move stack to report the exact rewind depth needed to restore solvability, alongside live per-worker metrics (`SolverTelemetry`).

---

## Android Platform Features

- **Live Updates (Android 16 / API 36+):** Uses `Notification.ProgressStyle` on Android 16+ (falling back to `NotificationCompat` on earlier API levels) to surface remaining tile counts, merge progress segments, worker status, an ongoing chronometer, and an **Unpin** receiver.
- **Home Screen App Widget:** A resizable `4×2` widget displaying campaign stars, daily streak, and active board progress with direct launch intents for **Resume**, **Daily Challenge**, and **Endless**.
- **Adaptive Layouts & Themes:** Responds to Window Size Classes (`NavigationBar` on compact screens, `NavigationRail` on tablets/foldables) with four theme presets (`Obsidian`, `Frost`, `Twilight`, `Graphite`).
- **Procedural Audio Synthesis:** Generates marimba/celesta envelopes, hover ticks, combo chimes, and victory arpeggios via `AudioTrack` without bundled media assets.

---

## Security & Cloud Persistence

- **Authentication:** Google Sign-In via Jetpack `CredentialManager` (`GetSignInWithGoogleOption`) backed by Firebase Authentication.
- **Firestore Schema & Rules:** Data is stored in Cloud Firestore under `/users/{userId}` with `/levelProgress/{levelId}` and `/dailyCompletions/{dateKey}` subcollections.
  - `firestore.rules` enforces strict owner-only access (`request.auth.uid == userId`), disables collection listing on `/users`, validates field types/ranges, and prevents `userId` or `createdAt` tampering.
  - Account deletion performs a server-checked cascade delete across subcollections and user documents, and purges local Firestore cache, Credential Manager state, and widget snapshots so deleted progress does not reappear on subsequent sign-in.

---

## Building & Testing Locally

### Prerequisites

- **JDK:** 21
- **Android SDK:** `platforms;android-36`, `platforms;android-36.1`, `build-tools;36.0.0`
- **Gradle Wrapper:** Gradle `9.3.1` (`minSdk 24`, `targetSdk 36`, `compileSdk 36.1`)

### Setup & Commands

```bash
# 1. Restore the debug signing keystore (if not already present)
base64 -d debug.keystore.base64 > debug.keystore

# 2. Initialize environment config
cp .env.example .env

# 3. Ensure Firebase config is present at app/google-services.json (for Auth & Firestore)

# 4. Run JVM & Robolectric tests (API 36)
./gradlew :app:testDebugUnitTest --console=plain

# 5. Build the Debug APK
./gradlew :app:assembleDebug --console=plain
```

Output path: `app/build/outputs/apk/debug/app-debug.apk`

### Firestore Security Rules Tests

Automated rules verification is located in `firestore.test.js` and validates unauthenticated denial, cross-user isolation, schema enforcement, and update immutability against the Firebase Emulator Suite.

---

## CI/CD & GitHub Releases

The workflow in `.github/workflows/build-apk.yml` runs on every branch push, pull request, `v*` tag push, and manual `workflow_dispatch`:

1. Extracts `versionName` and `versionCode` from `app/build.gradle.kts`.
2. Compiles Kotlin sources (`:app:compileDebugKotlin`) and runs unit + Robolectric tests (`:app:testDebugUnitTest`).
3. Builds `SumBreak-v<version>-debug.apk` (`:app:assembleDebug`) and, when release signing secrets are configured, `SumBreak-v<version>-release.apk` (`:app:assembleRelease`).
4. Uploads workflow artifacts and publishes a versioned GitHub Release (`v<version>`) marked as **Latest**.

### GitHub Actions Repository Secrets

Configure these under **Settings → Secrets and variables → Actions** for CI-built APKs:

| Secret | Required | Purpose |
| :--- | :---: | :--- |
| `GOOGLE_SERVICES_JSON` | For Auth & Sync | Contents of `app/google-services.json` injected at build time |
| `DEBUG_KEYSTORE_BASE64` | Optional (Debug) | Base64-encoded `debug.keystore` matching your Firebase SHA-1 fingerprint |
| `KEYSTORE_BASE64` | For Release APK | Base64-encoded upload `.jks` keystore (`keyAlias = "upload"`) |
| `STORE_PASSWORD` | For Release APK | Release keystore password |
| `KEY_PASSWORD` | For Release APK | Release key password |

To sign release builds with your own developer certificate, generate a personal keystore locally (`keyAlias` must be `upload`), add its SHA-1 fingerprint to Firebase Console if using Google Sign-In on release builds, and store the base64 output in `KEYSTORE_BASE64`:

```bash
keytool -genkeypair -v -keystore my-upload-key.jks -alias upload \
  -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Amirali Yazdani,O=Sum Break,C=US"
base64 -w 0 my-upload-key.jks
```
