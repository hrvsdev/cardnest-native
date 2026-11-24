# Feature 3: Card Detail & Checkout UX

## Goal

Make reading and copying card details during online checkout (both same-phone and laptop/desktop) fast, calm, and completely free of visual duplication.

---

## Screen Structure (Zero-Duplication Design)

### 1. Top App Bar
- **Left**: Back navigation (smooth shared-element return to Wallet Stack).
- **Right**:
  - **Edit** action (opens Card Editor pre-filled with this card).
  - Quiet **overflow menu (`⋮`)** containing:
    - **Customize Appearance** (opens Mobile Card Designer directly)
    - **Delete Card** (kept out of accidental thumb reach during checkout; triggers confirmation bottom sheet)

### 2. Hero 3D Flippable Card
- Arrives via smooth shared-element transition from the Wallet Stack.
- **Opens unmasked immediately** on the Front face (full readable card number + expiry for fast checkout reading on another screen).
- **Tap card** (or dedicated subtle Flip control): Smooth 3D perspective flip (`graphicsLayer` with `cameraDistance`) between Front and Back.
- **Back face security reveals**:
  - **CVV** and **Card PIN** stay masked by default until tapped directly on the back face.
  - Auto-re-hide revealed CVV/PIN after ~15 seconds or when flipping back to the front.
  - Support copying PIN cleanly if needed (e.g. long-press or inline copy when revealed).

### 3. Quick-Copy Action Bar (Action-Only, Directly Below Card)
- Compact M3 Expressive button group in immediate thumb reach, with **no repeated text values** of fields already displayed on the card:
  - **Copy Number** (copies raw digits without spaces)
  - **Expiry** (copies `MM/YY`)
  - **CVV** (shown when set; copies directly in 1 tap without requiring a card flip first)
- **Copy behavior & feedback**:
  - Crisp haptic tick (`HapticFeedbackType.TextHandleMove` / confirm haptic).
  - Brief inline checkmark / `"Copied"` state on the pressed button (~1.5s, non-blocking).
  - Attaches `ClipDescription.EXTRA_IS_SENSITIVE = true` unconditionally (`minSdk 33`).
  - Updates `usedAt = System.currentTimeMillis()` in the encrypted vault so frequently used cards stay near the top of the Wallet.
  - Triggers best-effort foreground clipboard auto-clear if enabled in Settings.

### 4. Supplemental Details (Only Info Not Visible on Front Face)
- **No repeated Number, Expiry, CVV, or PIN rows.**
- **Expiry notice**: Shown only when the card is **expired** or **expiring within 60 days**.
- **Cardholder Name**: Single quiet row with 1-tap copy (kept here since it is intentionally omitted from the front card face).
- **Notes**: Clean readable block shown only when non-empty (never placed on the physical card face).

---

## Delete Flow & Tombstones

- Selecting **Delete Card** from the top overflow menu opens a clear M3 confirmation sheet.
- Confirming deletion removes the card from the encrypted vault, records a `CardTombstone(cardId, deletedAt)` for multi-device `.cardnest` merge safety, and pops back to the Wallet.

---

## Edge Cases

- **Card with no CVV**: Hide the `CVV` button in the quick-copy bar cleanly (remaining buttons rebalance smoothly).
- **Card with no PIN**: Omit PIN on the card back (so CVV stands cleanly without an empty hairline divider).
- **Auto-lock while viewing Detail**: Locking immediately clears decrypted card data from state and routes to the Lock screen; re-unlocking resumes cleanly without leaking stale values.
- **Amex 15-digit & 4-digit CID**: Copy Number copies all 15 raw digits; CVV button copies all 4 digits (labeled `CID` or `CVV`).

---

## Implementation Checklist

- [ ] `CardDetailViewModel` (loads card reactively by ID, updates `usedAt` on copy, handles delete + tombstone creation)
- [ ] Sensitive clipboard helper (`EXTRA_IS_SENSITIVE = true` + optional auto-clear timer)
- [ ] Interactive 3D Front/Back flip with auto-re-hide timer for CVV & PIN
- [ ] M3 Expressive Quick-Copy button group (`Copy Number`, `Expiry`, `CVV`) with haptic & inline `"Copied"` state
- [ ] Conditional supplemental details (Expiry alert, Cardholder copy row, Notes)
- [ ] Overflow menu (`Customize Appearance`, `Delete Card`) + Delete confirmation sheet
- [ ] Unit tests for `usedAt` persistence, clipboard formatting, and tombstone creation on delete
