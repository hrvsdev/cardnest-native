# Roadmap

Product north star for CardNest v2. Remove a feature's bullets once it ships so this stays short and accurate.

---

## Now: Card Studio

- **Wallet prototype**: Debug builds open it first, with sample cards, the empty Wallet and a link to Card Studio. A card can be added by writing on it, but only until the app is closed. Still to build, in this order: the area under the card (card name, type, PIN, notes, name on card, a clear way to the CVV, Customize), opening Card Studio from there, and saving into the encrypted vault with the vault gate and `FLAG_SECURE` back on. Then lock and settings, a native-looking header and editor bar, tilt-responsive light, and the last late frames with 30 cards. Each card also builds its own shader the first time it shows, which stalls when many arrive at once.
- **v1 theme mapping**: Point each v1 card theme at its nearest preset when importing, including the dropped Green, Teal, Cyan, Purple, Fuchsia, and Rose.
- **Performance**: Measured when debug builds still opened Card Studio, a cold launch settles into it about 0.4 s after the window starts opening, and the first app frame is ready in about 0.21 s. Card Studio holds 120 fps apart from about 0.3% single late frames. Still open: those last frames, and the first open after a shader change, which takes about 0.55 s. Debug builds run at near release speed because the debugger is off; add `-Pdebuggable` to attach one.
- **App-wide text & numeral transitions**: Replace clunky text swaps across the app (shader/finish/preset titles, masked-to-revealed card digits, CVV/PIN reveals, action labels) with fluid, calm transitions without bounce or clipping.
- **Multi-color stop bar**: Support intentional multi-color card combinations cleanly inside the Colors workspace. Free color choices also need the room colors to cope with exact opposites, where the blended hue flips, and with a gray accent beside a bright body, where the top buttons fade into the room.

---

## Next: Phase 1 Core Offline Vault (`v2.0`, zero `INTERNET` permission)

Screens will use Navigation 3 (`androidx.navigation3`).

### Card Wallet (Home)
- Root screen with no bottom tab bar; overlapping physical card stack with masked numbers by default.
- Recency sort by `max(usedAt, modifiedAt)` with no favorites/pinning.
- `Lock` and `Settings` in the header, `+` in the search pill.
- Subtle expiry notice within 60 days (no loud warning badges on card faces) and a clean empty state offering Add Card and Import Backup.

### Card Detail & Checkout
- Shared-element entry from Wallet opening unmasked on the front face for fast checkout.
- Interactive 3D flip; CVV and PIN stay hidden on the back until tapped and auto-hide after 15 seconds or on flip.
- Action-only quick-copy bar below the card (Copy Number, Expiry, 1-tap CVV without flipping) with no duplicated field rows, updating `usedAt` and attaching `EXTRA_IS_SENSITIVE`.
- Supplemental section only for details omitted from the front: expiry alert, Cardholder Name copy row, and Notes.
- Edit action plus overflow menu (`Customize Appearance`, `Delete Card` recording a tombstone for merge safety).

### Card Editor (Add & Edit)
- Live card preview that auto-flips to the back when focusing CVV or PIN, with a handoff to Card Studio for appearance customization.
- Network told from the first six digits (no way to choose it by hand), smart `MM/YY` input, non-blocking Luhn warning, auto-filled most-common cardholder name on Add, and discard confirmation when dirty.

### Backup & Multi-Device Transfer (`.cardnest`)
- Export: length-first passphrase (12+ chars, confirmation field, optional offline EFF wordlist generator) with both Quick Share (`FileProvider` temp cache cleaned up afterward) and SAF file save (`ACTION_CREATE_DOCUMENT`).
- Import: accessible from Welcome, Empty Wallet, Settings, or opening a `.cardnest` file directly (if locked, prompt unlock first and resume import automatically).
- Decrypt and show a diff preview (`+new`, `updated`, `removed`, `unchanged`) with Merge (default, deterministic `VaultMerger` honoring tombstones) or Replace Local Vault.

### Settings, Lock Polish & Icon
- Settings groups: Appearance (theme, Material You dynamic color, Home masking), Security (auto-lock grace `Immediate`/`30s`/`1m`/`5m` plus instant screen-off lock, live `FLAG_SECURE`, foreground clipboard auto-clear), Backup status + biometric-gated Delete All Cards, About (version + external GitHub link).
- Elevate Vault Lock, Welcome, Device Security Gate, and Key Invalidated recovery screens to the visual craft bar set by Card Studio.
- Replace the placeholder launcher icon with a minimal modern icon.

---

## Pre-Launch (`v2.0`)

- Remove temporary debug vault-gate and `FLAG_SECURE` bypasses in `MainActivity`.
- Replace `LegacyV1Cleaner` (which currently deletes v1 data at startup) with a one-time importer reading `cards_data.json` and `auth_data.json`, supporting PIN, password, biometric, and unencrypted v1 vaults, and deleting v1 data only after a verified import. Signed-in v1 users keep newer cards only in Firebase (and sign-out clears local cards), so ship a small v1 update that copies Firebase cards locally first. Until this is done, do not install a v2 release build over v1.

---

## Later: Phase 2

- Google Drive `appDataFolder` backup/sync reusing the exact `.cardnest` encrypted format.
- Popular Indian card brand-inspired artworks (plugging into sealed `CardAppearance`).
- Offline card scan (NFC EMV tap-to-read or local OCR).
- Play Store release (closed testing or public listing, including signing and listing setup).
