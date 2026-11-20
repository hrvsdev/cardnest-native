# Architecture

## Tech Stack

| Concern | Choice | Notes |
| :--- | :--- | :--- |
| Language | Kotlin | Native Android, zero cross-platform bridges |
| UI | Jetpack Compose + Material 3 Expressive (`1.5.0+`) | Native Android 15/17 look (spring motion, floating toolbars, segmented lists) with 100% custom payment card visuals; native GPU `Modifier.blur()` available unconditionally |
| SDK Levels | `minSdk = 33` (Android 13+) | Unconditional `EXTRA_IS_SENSITIVE`, native splash, predictive back, modern Keystore |
| Navigation | Jetpack Navigation 3 (`androidx.navigation3`) | Developer-owned `SnapshotStateList` back stack of `@Serializable` keys rendered via `NavDisplay` |
| Local Storage | Jetpack DataStore | Single AES-256-GCM encrypted vault file + separate non-sensitive Preferences DataStore |
| Serialization | `kotlinx.serialization` (JSON) | Shared schema for local vault storage and `.cardnest` backup snapshots |
| Biometrics & Crypto | `AndroidKeyStore` + `androidx.biometric` | Hardware-backed key wrapping a 256-bit DEK; see `docs/SECURITY.md` |
| Dependency Injection | Manual DI (`AppContainer`) | Plain Kotlin container in `CardNestApp`; compile-time safe, zero DI framework overhead |
| Networking (Phase 1) | None | Zero `INTERNET` permission; no Firebase, no in-app updater |
| Testing | JUnit + Coroutines Test | Unit tests for crypto codecs, card BIN/formatting/validation, and vault merge logic |

---

## Core Architectural Rules

1. **Unidirectional Data Flow (UDF)**: Repositories own and expose read-only `StateFlow`s. ViewModels derive UI state from repositories and expose explicit user intents/actions. No top-level global `MutableStateFlow` singletons and no global callback registries (unlike v1's `State.kt` and `Actions.kt`).
2. **Single Source of Truth**: The vault is always encrypted at rest. When unlocked, the repository holds the decrypted vault state in memory; when locked (auto-lock or manual lock), the in-memory DEK and decrypted card list are cleared immediately.
3. **Transport-Agnostic Backups**: Serialization, passphrase encryption, and merging are completely decoupled from where backup bytes live, so Phase 2 cloud sync drops in as an add-on without refactoring core layers.
4. **Clean Cutover from v1**: Keeps `applicationId = "app.cardnest"` (`.debug` for debug builds) at `2.0.0` (`versionCode = 20000`), using new storage filenames and a new Keystore alias so legacy v1 data can never collide.

---

## Package Layout

```text
app.cardnest
├── CardNestApp.kt             # Application subclass owning AppContainer
├── MainActivity.kt            # Single-activity host, FLAG_SECURE, lifecycle auto-lock hooks
├── di/
│   └── AppContainer.kt        # Manual DI graph & ViewModel factories
├── domain/
│   ├── model/                 # Card, CardNetwork, CardTheme, VaultSnapshot, Tombstone
│   ├── card/                  # BIN detection, network-aware formatting, Luhn & expiry validation
│   └── merge/                 # Deterministic VaultMerger (updatedAt + tombstones)
├── security/
│   ├── KeystoreManager.kt     # AndroidKeyStore key & BiometricPrompt auth setup
│   ├── VaultCrypto.kt         # AES-256-GCM vault encryption/decryption
│   ├── BackupCodec.kt         # Versioned .cardnest passphrase encryption/decryption
│   └── SessionManager.kt      # In-memory DEK lifecycle & auto-lock grace timer
├── data/
│   ├── storage/               # Encrypted vault DataStore & Preferences DataStore
│   ├── repository/            # VaultRepository, PreferencesRepository
│   └── backup/                # BackupTransport abstraction + Local SAF / Share Sheet impl
└── ui/
    ├── navigation/            # Nav3 keys, NavDisplay setup, transitions
    ├── theme/                 # Colors, typography, card gradients, shapes
    ├── components/            # Reusable card visuals, inputs, sheets, haptics
    └── screens/               # Feature screens + screen-scoped ViewModels
        ├── lock/
        ├── wallet/
        ├── detail/
        ├── editor/
        ├── backup/
        └── settings/
```

---

## Data Flow & Backup Boundary

```text
UI (Compose Screens + ViewModels)
        │
        ▼
VaultRepository  ◄──►  SessionManager (in-memory DEK + auto-lock timer)
   │        │
   │        └──► VaultCrypto + Encrypted Vault DataStore (always encrypted on disk)
   │
   └──► BackupCodec + VaultMerger (pure Kotlin, unit-tested)
              │
              ├── Phase 1: LocalFileBackup (SAF picker + FileProvider Quick Share)
              └── Phase 2 (future): GoogleDriveBackup (Drive API v3 appDataFolder)
```

---

## Key Decisions Log

| Decision | Choice | Rationale |
| :--- | :--- | :--- |
| Backend sync | Removed Firebase completely | Sole/small-scale usage (~2 devices, edited every ~2 months) does not justify server liability or realtime sync race conditions. |
| App ID | Keep `app.cardnest` | Preserves app identity and existing `.debug` side-by-side workflow; new storage/Keystore names avoid v1 collisions. |
| Storage engine | Single encrypted DataStore file | Small dataset (~5-50 cards); avoids KSP/Room boilerplate, hides card count/metadata at rest, and shares the `.cardnest` snapshot schema. |
| `minSdk` | `33` (Android 13+) | Both target devices are Android 15+; unlocks native `Modifier.blur()`, unconditional `EXTRA_IS_SENSITIVE`, predictive back, and clean Keystore APIs. |
| Navigation | Jetpack Navigation 3 | Official Compose-first library with developer-owned back stack; replaces unmaintained Voyager. |
| DI | Manual `AppContainer` | App has ~5 core services; compile-time safe with zero library or KSP overhead. |
| In-app updater | Dropped | Ships Phase 1 with zero `INTERNET` permission; GitHub APK updates can be tracked externally (e.g. Obtainium). |
| Design system | Material 3 Expressive + custom cards | Native modern Android feel (springs, floating toolbars, segmented lists, Material You) instead of v1's iOS-like custom chrome; payment cards remain bespoke. |
