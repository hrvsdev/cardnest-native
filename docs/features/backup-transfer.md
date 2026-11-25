# Feature 5: Backup & Multi-Device Transfer (`.cardnest`)

## Goal

Enable effortless, zero-server backup and 2-device sharing using passphrase-encrypted `.cardnest` files, built on a transport-agnostic codec and merge engine so Phase 2 Google Drive `appDataFolder` drops in later with zero refactor.

*(Cryptographic parameters, Argon2id costs, AAD header format, and passphrase hygiene are specified in `docs/SECURITY.md`.)*

---

## Export Flow

- **Entry point**: Settings -> **Backup & Transfer** -> **Export Vault**.
- **Passphrase setup**:
  - Length-first passphrase input (>= 12 chars, spaces & Unicode allowed) with live strength feedback and a **Confirm Passphrase** field.
  - Optional 1-tap **Generate Passphrase** button (offline EFF wordlist, 4-5 readable words + 1-tap copy with `EXTRA_IS_SENSITIVE = true`) for quick one-time device transfers.
- **Two delivery actions on the same screen**:
  - **Share to Device**: Writes the encrypted `.cardnest` payload to a temporary file inside private app cache, exposes it via `FileProvider` to Android's Share Sheet (1-tap **Quick Share** to your second phone), and deletes the temporary cache file afterward (plus sweeps any leftover cache files on next app start).
  - **Save Backup File**: Uses Android Storage Access Framework (`ACTION_CREATE_DOCUMENT`, zero storage permissions needed) with default filename `cardnest-YYYY-MM-DD.cardnest`.
- **Backup tracking**: Records `lastBackupAt` timestamp in Preferences DataStore and displays a quiet `"Last backed up: ..."` subtitle inside Settings -> Backup & Transfer (never intrusive popups on Home).

---

## Import Flow

- **Entry points**:
  1. First-Launch Welcome screen (**Import `.cardnest` Backup**)
  2. Empty Wallet screen (**Import Backup**)
  3. Settings -> **Backup & Transfer** -> **Import Vault** (via SAF `ACTION_OPEN_DOCUMENT`)
  4. Opening a `.cardnest` file directly from Files / Quick Share (`intent-filter` handling incoming `.cardnest` URIs)
- **Locked-app deep-link guard**:
  - If opened via a `.cardnest` file while CardNest is locked, store the pending URI in memory, prompt `BiometricPrompt` unlock first (to obtain the local DEK), and seamlessly resume the import screen without making the user pick the file again.
- **Decrypt & Preview Diff (before modifying local data)**:
  - Prompt for the backup passphrase (showing non-blocking Argon2id progress while deriving key on `Dispatchers.Default`).
  - On wrong passphrase or tampered/corrupted file, show `"Incorrect passphrase or corrupted backup file"` without leaving partial state.
  - Once decrypted, show a clear **Import Preview Summary**:
    - Backup date (`exportedAt`) and total card count.
    - Exact merge diff preview: `+X new`, `Y updated`, `Z removed (tombstones)`, `W unchanged`.
  - Two explicit import modes:
    - **Merge (Default & Recommended)**: Runs deterministic `VaultMerger`.
    - **Replace Local Vault**: Overwrites local vault completely, with a clear warning showing how many local cards will be replaced.

---

## Deterministic `VaultMerger` Rules

Merges `local: VaultSnapshot` and `incoming: VaultSnapshot` purely by `cardId`:

1. **Card exists in both, no newer tombstone**: Keep the record with the higher `modifiedAt`; preserve `max(local.usedAt, incoming.usedAt)`.
2. **Card exists on one side only, no tombstone on the other**: Include the card.
3. **Card exists on one side, tombstone exists on the other**:
   - If `tombstone.deletedAt >= card.modifiedAt`: Keep the tombstone (card stays deleted and does not resurrect).
   - If `card.modifiedAt > tombstone.deletedAt`: Keep the card (it was re-edited/re-created after deletion).
4. **Tombstone exists on both sides**: Keep the tombstone with the newer `deletedAt`.
5. **Tombstone pruning**: Retain tombstones indefinitely (tiny footprint for a personal card vault) or prune only after a very long window (e.g. > 2 years) so infrequent 2-month syncs never lose deletion history.

---

## Edge Cases

- **Empty vault export**: Warn or disable Export if 0 cards exist (no point creating an empty backup).
- **Schema version mismatch**: If importing a `.cardnest` file from a newer app version (`version > SUPPORTED_VERSION`), show a clear `"Update CardNest to import this backup"` message instead of failing generically.
- **Zero plaintext on disk**: Encrypted bytes are written directly to the output `OutputStream`; plaintext vault JSON is never written to temp storage.

---

## Implementation Checklist

- [x] Offline EFF wordlist & `PassphraseGenerator` + strength estimator
- [x] `BackupCodec` (Argon2id via `argon2kt`, NFC normalization, buffer zeroing, AES-256-GCM with canonical AAD header, schema version check)
- [x] Pure Kotlin `VaultMerger` + `MergePreview` diff calculator
- [ ] `BackupTransport` abstraction + `LocalFileBackup` (SAF create/open + `FileProvider` Share Sheet + cache cleanup)
- [ ] `AndroidManifest.xml` `FileProvider` + `.cardnest` incoming file `intent-filter` + locked-launch pending URI handoff
- [ ] Export & Import Compose screens with live strength meter and diff preview
- [ ] Track & display quiet `lastBackupAt` in Preferences
- [ ] Unit tests for `BackupCodec` (round-trip, wrong passphrase, tampered AAD header, unsupported version) and `VaultMerger` (adds, updates, tombstone deletions, `usedAt` preservation)
