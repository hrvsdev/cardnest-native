# Security

## Core Promises

- **Encrypted at rest**: All cards, metadata, and tombstones live in a single AES-256-GCM encrypted vault file on disk; there is no unencrypted storage mode.
- **Offline-first, zero server**: Phase 1 has zero `INTERNET` permission and no developer backend. Future Phase 2 Drive sync uploads the same passphrase-encrypted `.cardnest` blob.
- **Zero secret leakage**: Do not log card numbers, CVVs, expiries, cardholder names, passphrases, or keys. OS auto-backup and device-to-device migration are disabled (`allowBackup="false"`, strict `data_extraction_rules.xml`).
- **Screen & clipboard protection**: `FLAG_SECURE` is enabled by default on `MainActivity` (toggleable in Settings), and copied card fields attach `ClipDescription.EXTRA_IS_SENSITIVE = true`. Wallet search asks the keyboard not to learn from what is typed (`IME_FLAG_NO_PERSONALIZED_LEARNING`), never matches CVV or PIN, and is not saved. *(Debug builds temporarily bypass the vault gate and `FLAG_SECURE` during Card Studio iteration; restore before release.)*

## Local Unlock & Session

- **Envelope encryption**: An `AndroidKeyStore` wrapping key (KEK, `cardnest_vault_kek_v2`, surviving new biometric enrollments) wraps a random 256-bit DEK. The unwrapped DEK stays in memory inside `SessionManager` only while unlocked.
- **Device gate**: Unlock uses native `BiometricPrompt` (`BIOMETRIC_STRONG | DEVICE_CREDENTIAL`) and blocks vault creation when `KeyguardManager.isDeviceSecure` is false. `KeyPermanentlyInvalidatedException` routes to a recovery flow (restore from `.cardnest` or start fresh).
- **Auto-lock**: Manual lock and `ACTION_SCREEN_OFF` clear the DEK and decrypted state immediately. Background app-switching uses a configurable monotonic `SystemClock.elapsedRealtime()` grace period (default 1 minute) for smooth checkout.
- **Open hardening option**: `KeystoreManager` currently uses a 10-second hardware-authenticated window. On `minSdk 33`, Android supports per-use `CryptoObject` with `BIOMETRIC_STRONG | DEVICE_CREDENTIAL`; re-evaluate if stricter per-operation binding is wanted.

## `.cardnest` Backups & v1 Upgrade

- **Passphrase encryption**: Backups use a user passphrase (12+ chars, NFC-normalized, buffers zeroed after derivation), Argon2id, and AES-256-GCM with canonical header fields bound as AAD so tampering or wrong passphrases fail cleanly. Exact KDF/cipher constants live in `BackupCodec.kt`.
- **Tombstones**: Decrypted snapshots include `CardTombstone(cardId, deletedAt)` so cross-device merges preserve deletions.
- **v1 upgrade safety**: Existing v1 users share `app.cardnest`. Current code still runs `LegacyV1Cleaner` at startup; replace it with a verified one-time importer before v2 release (see `docs/ROADMAP.md`) and do not install a v2 release build over v1 until then.

## Threat Model

Mitigates casual unlocked access (biometrics + auto-lock), stolen locked phone / filesystem dumps (Keystore KEK + AES-256-GCM), compromised backup files (passphrase + Argon2id + AAD), shoulder surfing / Recents / clipboard previews (`FLAG_SECURE`, masking, `EXTRA_IS_SENSITIVE`), and network exfiltration (zero `INTERNET`). Rooted devices and live runtime memory tampering while unlocked are out of scope.
