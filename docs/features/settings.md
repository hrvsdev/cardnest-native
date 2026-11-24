# Feature 6: Settings & App Controls

## Goal

Provide focused, high-value appearance, security, and data controls using native Material 3 Expressive Segmented List Items, with zero account or sync clutter.

---

## Screen Structure

Accessed from the **Settings** action in the Home Floating Toolbar. Organized into 4 clean M3 Expressive Segmented List groups:

### 1. Appearance
- **Theme**: `System` *(default)* | `Dark` | `Light` (selection bottom sheet or dialog).
- **Dynamic Color (Material You)**: Toggle *(default ON)*. When disabled, falls back to a curated CardNest brand seed palette.
- **Mask card numbers on Home**: Toggle *(default ON)*. Controls card number masking in the Wallet Stack (Card Detail always opens unmasked).

### 2. Security
- **Auto-lock timeout**: `Immediate` | `30 seconds` | `1 minute` *(default)* | `5 minutes`.
  - Applies when switching away to another app while the screen stays on.
  - Subtitle clearly notes: `"Always locks immediately when screen turns off."`
- **Block screenshots (`FLAG_SECURE`)**: Toggle *(default ON)*. Updates `MainActivity` window flags live without restarting the app, blocking screenshots, screen recordings, and Recents thumbnails.
- **Auto-clear clipboard**: `Off` | `30 seconds` | `1 minute` *(default)* | `2 minutes`.
  - Best-effort foreground clear (`ClipboardManager.clearPrimaryClip()`). `ClipDescription.EXTRA_IS_SENSITIVE = true` is always enabled unconditionally regardless of this setting.

### 3. Backup & Data
- **Backup & Transfer (`.cardnest`)**: Navigates to Export / Import flow.
  - Quiet subtitle displays `"Last backed up: <relative date>"` or `"Not backed up yet"`.
  - *(Phase 2 slot: Google Drive `appDataFolder` backup/sync drops directly into this group later.)*
- **Delete All Cards**:
  - Destructive action gated behind a clear confirmation sheet **plus** a fresh `BiometricPrompt` verification.
  - Wipes all cards and tombstones from the encrypted vault (keeping the local Keystore key and app preferences intact).

### 4. About
- **Version**: `CardNest v2.0.0` (from `BuildConfig.VERSION_NAME`).
- **Source Code**: Opens the GitHub repository via Android's standard `ACTION_VIEW` browser intent (requires zero `INTERNET` permission in CardNest).

---

## Persistence (`PreferencesDataStore`)

All preferences are non-sensitive and stored in a dedicated `preferences_v2.json` Jetpack DataStore:

- `themeMode: ThemeMode = ThemeMode.SYSTEM`
- `useDynamicColor: Boolean = true`
- `maskCardNumbersOnHome: Boolean = true`
- `autoLockTimeout: AutoLockTimeout = AutoLockTimeout.ONE_MINUTE`
- `flagSecureEnabled: Boolean = true`
- `clipboardClearTimeout: ClipboardClearTimeout = ClipboardClearTimeout.ONE_MINUTE`
- `lastBackupAt: Long? = null`

---

## Edge Cases

- **Toggling `FLAG_SECURE` live**: Applies immediately to `MainActivity.window` via a reactive collector in `MainActivity`.
- **Delete All Cards when vault is empty**: Disable or show subtle `"No cards to delete"` feedback instead of prompting biometrics unnecessarily.

---

## Implementation Checklist

- [ ] `AppPreferences` model + `PreferencesDataStore` + `PreferencesRepository`
- [ ] `SettingsViewModel` (reactive preference updates, biometric-gated Delete All Cards)
- [ ] Settings screen using M3 Expressive Segmented List Items across the 4 groups
- [ ] Live `FLAG_SECURE` observer in `MainActivity`
- [ ] Unit tests for `PreferencesRepository` serialization & defaults
