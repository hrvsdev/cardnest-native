# Security Specification

## Core Security Guarantees

1. **Always encrypted at rest**: There is no unencrypted vault mode. All cards and metadata inside the local vault are encrypted as a single AES-256-GCM payload on disk.
2. **Offline-first, zero server (Phase 1)**: Zero `INTERNET` permission in `AndroidManifest.xml`. The OS physically prevents network exfiltration.
3. **Zero developer access (Phase 1 and Phase 2)**: No developer-owned backend. Any future Phase 2 cloud sync (Google Drive `appDataFolder`) only uploads the exact same passphrase-encrypted `.cardnest` blob.
4. **No secrets in logs or backups**: Never log card numbers, CVVs, expiries, cardholder names, passphrases, or keys.

---

## Local Encryption & Device Unlock

CardNest v2 uses **envelope encryption** (aligned with modern E2EE client benchmarks like `ente.com/architecture`) backed by `AndroidKeyStore` and native `BiometricPrompt`, with no daily master password initially.

### Key Hierarchy

1. **Master Wrapping Key (KEK)**:
   - Stored in `AndroidKeyStore` under alias `cardnest_vault_kek_v2` (distinct from v1's `CardNestKey`).
   - Algorithm: `AES/GCM/NoPadding`, 256-bit key.
   - `setUserAuthenticationRequired(true)`
   - `setUserAuthenticationParameters(10, AUTH_BIOMETRIC_STRONG or AUTH_DEVICE_CREDENTIAL)`
   - `setInvalidatedByBiometricEnrollment(false)` so enrolling a new fingerprint does not permanently destroy access to the offline vault.
   - **Why a 10-second validity window instead of `CryptoObject`**: Android forbids passing a `CryptoObject` when `DEVICE_CREDENTIAL` is enabled in `BiometricPrompt` (throws `IllegalArgumentException`). Using a 10-second hardware-authenticated window allows seamless fallback to the phone's PIN/pattern/password while keeping the KEK hardware-gated.
2. **Data Encryption Key (DEK)**:
   - Random 256-bit AES key generated once via `KeyGenerator` when initializing a new vault.
   - Encrypted (wrapped) by the Keystore KEK and stored locally alongside its 12-byte IV.
   - Held **only in memory** inside `SessionManager` while the vault is unlocked.
3. **Vault Payload**:
   - The full serialized `VaultSnapshot` JSON (cards + tombstones) is encrypted with the DEK using `AES/GCM/NoPadding` (fresh 12-byte random IV per write, 128-bit auth tag).
   - Encrypting the whole snapshot hides even card count, IDs, and modification timestamps at rest.

### Unlock & Guardrails

- **Device lock check**: Before creating or unlocking a vault, verify `KeyguardManager.isDeviceSecure`. If the device has no lock screen configured, block vault creation and prompt the user to enable a system screen lock.
- **`BiometricPrompt` configuration**:
  - `setAllowedAuthenticators(BIOMETRIC_STRONG or DEVICE_CREDENTIAL)`
  - Do **not** call `setNegativeButtonText(...)` (mutually exclusive with `DEVICE_CREDENTIAL`).
  - On `onAuthenticationSucceeded`, immediately initialize the Keystore cipher within the 10-second window, unwrap the DEK into `SessionManager`, and decrypt the vault into memory.
- **Invalidated key handling**: Catch `KeyPermanentlyInvalidatedException` (e.g. if the user disabled their system screen lock completely). Never crash silently; show a clear recovery screen allowing vault reset or restore from a `.cardnest` backup.

---

## Session Lifecycle & Auto-Lock

- **Auto-lock grace period**: Configurable in Settings: `Immediate`, `30 seconds`, `1 minute` (default), `5 minutes`.
  - Defaulting to `1 minute` keeps online checkout smooth when switching back and forth between CardNest and a browser to copy card number, expiry, and CVV.
- **Manual lock**: One-tap Lock action clears the session immediately.
- **On lock**:
  - Clear the in-memory DEK reference and wipe sensitive byte arrays where possible.
  - Clear the decrypted card list from repository `StateFlow` state.
  - Route immediately back to the Lock screen.

---

## `.cardnest` Encrypted Backup Format

Exported files are used for both offline backups and cross-device transfers (SAF + Quick Share), and will be reused as-is for Phase 2 Google Drive `appDataFolder`.

### Cryptographic Primitives & Passphrase Rules

- **Passphrase requirement**: Always encrypted with a user-entered or generated passphrase (never a short numeric PIN). No separate recovery key is used; the backup passphrase itself is the single recovery secret.
- **Length-first UX (NIST/OWASP)**: Minimum **12 characters** (recommend 16+ characters or 4+ words), allowing spaces and any Unicode characters, with a live strength meter and no forced-symbol checkboxes.
- **Built-in generator**: Optional 1-tap offline passphrase generator (EFF wordlist, 4-5 readable words) for quick one-time device transfers.
- **Export confirmation**: Require confirming the passphrase on export so typos cannot silently produce undecryptable files.
- **Normalization & hygiene**: Normalize passphrases with `Normalizer.Form.NFC` before UTF-8 encoding, and zero passphrase `CharArray` / `ByteArray` buffers in a `finally` block immediately after key derivation.
- **KDF**: **Argon2id** (RFC 9106) via `argon2kt` (`com.lambdapioneer.argon2kt:argon2kt`), running on `Dispatchers.Default`:
  - `memoryKiB = 32768` (32 MiB, above OWASP's 19 MiB floor)
  - `iterations = 3`
  - `parallelism = 1`
  - `outputLength = 32` bytes (256-bit AES key)
  - `salt = 16` random bytes (`SecureRandom`) per export
- **AEAD Cipher**: `AES/GCM/NoPadding`, 256-bit key, fresh 12-byte random IV per export, 128-bit authentication tag.
- **Header integrity (AAD)**: All header fields (`format`, `version`, `kdf`, `kdfParams`, `cipher`, `salt`, `iv`) are serialized canonically and passed as **Additional Authenticated Data (AAD)** to AES-GCM so any tampering with KDF parameters or metadata fails decryption.
- **Clean failure**: Wrong passphrases fail via `AEADBadTagException` and surface a generic `"Incorrect passphrase or corrupted backup file"` message.

### Container Envelope (JSON)

```json
{
  "format": "cardnest-vault",
  "version": 1,
  "kdf": {
    "algorithm": "argon2id",
    "memoryKiB": 32768,
    "iterations": 3,
    "parallelism": 1,
    "salt": "<base64-16-bytes>"
  },
  "cipher": {
    "algorithm": "AES-256-GCM",
    "iv": "<base64-12-bytes>"
  },
  "payload": "<base64-ciphertext-plus-16-byte-tag>"
}
```

Storing the exact KDF parameters in the authenticated header keeps older backups decryptable even if future versions raise Argon2id costs.

### Decrypted Payload (`VaultSnapshot`)

- `schemaVersion: Int`
- `exportedAt: Long` (epoch millis)
- `cards: List<CardRecord>`
- `tombstones: List<CardTombstone>` (`cardId`, `deletedAt`) so merging across two devices respects deletions and avoids resurrecting deleted cards.

---

## OS-Level Hardening

- **Screen protection**: `WindowManager.LayoutParams.FLAG_SECURE` enabled by default on `MainActivity` (blocks screenshots, screen recording, and Recents app-switcher thumbnails), with an explicit toggle in Settings.
- **Sensitive clipboard**: Every copied card field attaches `PersistableBundle` with `ClipDescription.EXTRA_IS_SENSITIVE = true` (unconditional on `minSdk 33`) so values do not preview in the Android clipboard overlay. Optional best-effort clipboard auto-clear timer while the app is foregrounded.
- **No OS auto-backup**: `android:allowBackup="false"` and strict `data_extraction_rules.xml` excluding all vault and key files from Android Auto Backup and device-to-device migration.
- **Legacy v1 cleanup**: On first launch of v2, delete legacy v1 DataStore files (`cards_data.json`, `auth_data.json`, `preferences_data.json`) and Keystore alias `CardNestKey` if present.

---

## Threat Model Summary

| Threat | Mitigation |
| :--- | :--- |
| Casual physical access to unlocked phone | Auto-lock timer + manual Lock + `BiometricPrompt` gate |
| Stolen locked phone / raw filesystem dump | Hardware-backed Keystore KEK + AES-256-GCM encrypted vault on disk |
| Compromised `.cardnest` backup file (cloud/USB/transfer) | Strong user passphrase + memory-hard Argon2id + AES-256-GCM with AAD |
| Shoulder surfing / Recents preview / clipboard preview | `FLAG_SECURE`, masked card numbers by default, hidden CVV, `EXTRA_IS_SENSITIVE` |
| Network exfiltration / malicious server | Zero `INTERNET` permission in Phase 1; zero developer backend |
| Rooted device / runtime memory tampering while unlocked | Out of scope (standard mobile threat model; minimized by clearing DEK on lock) |
