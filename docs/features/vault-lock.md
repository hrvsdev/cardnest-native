# Feature 1: Vault Lock & Session

## Goal

Keep the vault always encrypted at rest while making daily unlock instant via native Android biometrics / device credentials, without getting in the way during online checkout.

---

## Screens & Flows

### 1. Device Security Gate (Blocking)
- Shown only when `KeyguardManager.isDeviceSecure == false`.
- Explains that CardNest requires a system screen lock (PIN, pattern, password, or biometrics) to protect the encrypted vault.
- Primary action: **Open Security Settings** (`Settings.ACTION_SECURITY_SETTINGS`).
- Automatically re-checks on `ON_RESUME` and proceeds as soon as a lock is enabled.

### 2. First-Launch Welcome Screen
- Shown once when no local v2 vault exists yet (and `isDeviceSecure == true`).
- Briefly explains what CardNest v2 is (offline-only, always encrypted with your device lock, zero server).
- Two clear actions:
  - **Create New Vault**: Runs `BiometricPrompt` (`BIOMETRIC_STRONG | DEVICE_CREDENTIAL`), generates the Keystore KEK + random 256-bit DEK, persists an empty encrypted vault, and routes to the Card Wallet.
  - **Import `.cardnest` Backup**: Same local vault key initialization, then routes directly into the `.cardnest` import flow (designed for fast second-device setup).

### 3. Lock Screen (Returning Launch & Auto-Lock)
- Minimal M3 Expressive surface with the CardNest icon, brief locked status, and a prominent **Unlock** button.
- **Auto-triggers `BiometricPrompt` immediately** on cold launch and whenever returning to the app in a locked state.
- If the user cancels/dismisses the prompt, they remain on the Lock screen and can tap **Unlock** manually.
- On `onAuthenticationSucceeded`: unwraps the DEK via the Keystore KEK within the 10-second hardware window, decrypts the vault into `VaultRepository`, and routes to the last destination (or Home Wallet on cold launch).

### 4. Key Invalidated Recovery Screen
- Triggered if `KeyPermanentlyInvalidatedException` occurs (for example, if the user disabled their system screen lock completely).
- Explains clearly why the existing local encrypted vault can no longer be opened.
- Actions:
  - **Import `.cardnest` Backup** (replaces unreadable vault after restoring)
  - **Start Fresh Vault** (with confirmation dialog; deletes unreadable vault and creates a new one)

---

## Auto-Lock & Session Rules

- **Background grace timer (app switch while screen stays on)**:
  - Starts on `ON_STOP` using monotonic `SystemClock.elapsedRealtime()` (immune to manual clock changes).
  - Options in Settings: `Immediate`, `30s`, `1 min` *(default)*, `5 min`.
  - If the user returns before the grace period expires, the session stays unlocked (ideal for copying card number, expiry, and CVV during checkout).
  - If the timer elapses while backgrounded (or on return after expiry), the session locks immediately.
- **Instant lock on screen off / phone lock**:
  - Listening to `Intent.ACTION_SCREEN_OFF` (dynamically registered only while unlocked) plus checking `!powerManager.isInteractive` on `ON_STOP` locks the vault **immediately**, bypassing any remaining grace period.
- **Manual lock**:
  - One-tap **Lock** action in the top app bar locks immediately.
- **What locking does**:
  - Clears the in-memory DEK in `SessionManager`.
  - Clears decrypted cards from `VaultRepository` state.
  - Unregisters the `ACTION_SCREEN_OFF` receiver.
  - Replaces/overlays navigation with the Lock screen so sensitive content cannot flash back on resume.
- **Legacy v1 cleanup**:
  - On first launch of v2, silently deletes any leftover v1 DataStore files (`cards_data.json`, `auth_data.json`, `preferences_data.json`) and old Keystore alias (`CardNestKey`).

---

## Edge Cases

- **App killed by OS in background**: Cold start always boots into the Lock screen (DEK is never persisted in plaintext).
- **Multi-window / split screen**: Pausing without `ON_STOP` keeps the card visible while the user types into a browser side-by-side; locking occurs once the app stops or screen turns off.
- **Prompt lockout (`ERROR_LOCKOUT` / `ERROR_LOCKOUT_PERMANENT`)**: Surface the system message clearly on the Lock screen; user can still use device credential fallback when supported.

---

## Implementation Checklist

- [x] `KeystoreManager` (`cardnest_vault_kek_v2`, 10s validity window, `setInvalidatedByBiometricEnrollment(false)`)
- [x] `VaultCrypto` (AES-256-GCM DEK wrapping & vault payload encryption)
- [x] `SessionManager` (in-memory DEK, `elapsedRealtime` grace timer, `ACTION_SCREEN_OFF` instant lock)
- [x] Legacy v1 file & Keystore alias cleanup
- [ ] Device Security Gate screen (`isDeviceSecure` check)
- [ ] First-Launch Welcome screen (Create New / Import Backup)
- [ ] Lock screen with auto-triggered `BiometricPrompt`
- [ ] Key Invalidated recovery screen
- [x] Unit tests for `SessionManager` auto-lock & screen-off logic
