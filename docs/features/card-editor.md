# Feature 4: Card Editor (Add & Edit)

## Goal

Make adding or updating a payment card effortless, accurate across all card networks, and visually tactile, while keeping card appearance customization cleanly separated into the dedicated Mobile Card Designer.

---

## Screen Structure & Flow

### 1. Top Bar
- **Left**: Close / Back (shows discard confirmation dialog if there are unsaved changes).
- **Title**: `Add Card` or `Edit Card`.
- **Right**: Primary **Save** action.

### 2. Live Interactive Card Preview
- Sits cleanly at the top of the Editor and updates live on every keystroke.
- **Auto-flip on focus**: Focusing **CVV** or **Card PIN** smoothly flips the preview card (spring-driven 3D flip) to its Back face; focusing Front fields (**Card Number**, **Expiry**, **Issuer**, **Nickname**, **Type**) flips it smoothly back to the Front.
- **Appearance customization entry**: Clean **Customize Appearance** action launches the dedicated Mobile Card Designer (keeping the Editor form uncluttered).
- **Smart default appearance**: Newly added cards start with a tasteful curated preset automatically assigned (avoiding duplicate looks back-to-back where possible).

### 3. Form Fields & Smart Defaults
- **Card Number** *(required)*:
  - Numeric keyboard with live network-aware spacing (`4-4-4-4`, `4-6-5`, `4-6-4`).
  - Automatic BIN detection as digits are typed; stops auto-overriding once the user manually selects a network (resets if number is cleared).
- **Expiry Date (`MM/YY`)** *(required)*:
  - Auto-formats `/`, auto-prepends `0` when first digit is `2-9`, rejects impossible months (`00`, `13-99`).
  - Non-blocking hint if the entered date is already in the past (still allowed to save).
- **CVV / CID** *(optional)*:
  - 3 digits standard; 4 digits for Amex; 3-4 digits for `Other`.
- **Cardholder Name** *(required)*:
  - **Auto-fills** on Add with the most common cardholder name from existing cards in the vault (still immediately editable for family/shared cards).
- **Issuer / Bank** *(optional)*: e.g. `HDFC`, `ICICI`, `SBI`, `Axis`.
- **Nickname / Variant** *(optional)*: e.g. `Millennia`, `Amazon Pay`, `Cashback`.
- **Card Type** *(optional)*: Segmented M3 Expressive selector (`Credit`, `Debit`, `Prepaid`).
- **Payment Network** *(required, auto-detected + manually overridable)*:
  - **Visa**, **Mastercard**, **RuPay**, **Amex**, **Diners Club**, **Discover**, **Other**.
- **Card PIN** *(optional)*: 4 to 6 digits, masked input with reveal eye toggle.
- **Notes** *(optional)*: Short multiline field (e.g. cashback perks, billing ZIP, international usage notes).

---

## Supported Payment Networks & Validation Rules

| Network | BIN Prefixes | Length | Grouping | CVV Length |
| :--- | :--- | :--- | :--- | :--- |
| Visa | `4` | 16 | `4-4-4-4` | 3 |
| Mastercard | `51-55`, `2221-2720` | 16 | `4-4-4-4` | 3 |
| RuPay | `60`, `6521-6522`, `81-82`, `508` | 16 | `4-4-4-4` | 3 |
| Amex | `34`, `37` | 15 | `4-6-5` | 4 |
| Diners Club | `300-305`, `36`, `38-39` | 14 | `4-6-4` | 3 |
| Discover | `6011`, `644-649`, `65` | 16 | `4-4-4-4` | 3 |
| Other | Fallback | 12-19 | `4-4-4-...` | 3-4 |

- **Luhn checksum**: Evaluated live/on-submit as a **non-blocking warning** (`"Double-check card number"`) so legitimate quirky prepaid/virtual cards are never hard-blocked.
- **RuPay vs. Discover overlap**: Check specific RuPay BIN prefixes (`6521`, `6522`, `607`, `608`, etc.) before generic Discover `65` / `6011`, and always allow manual network override.

---

## Save & Navigation Behavior

- **Add mode**: Generates a new unique card ID (UUID/NanoID), sets `createdAt` and `modifiedAt`, persists to the encrypted vault, and navigates to the new card's Detail screen (popping Editor off the back stack).
- **Edit mode**: Updates `modifiedAt` (preserving `usedAt` and `createdAt`), persists to the encrypted vault, and pops back to the updated Card Detail screen.

---

## Implementation Checklist

- [ ] Pure Kotlin `CardNetworkDetector` (BIN detection with RuPay/Discover disambiguation)
- [ ] Pure Kotlin `CardFormatter` & `CardValidator` (network-aware grouping, Luhn non-blocking check, `MM/YY` validation)
- [ ] `CardEditorViewModel` (most-common cardholder auto-fill, dirty-state tracking, auto-flip focus state, save logic)
- [ ] Card Editor screen with live auto-flipping preview + **Customize Appearance** handoff
- [ ] Discard unsaved changes confirmation dialog
- [ ] Comprehensive unit tests for BIN detection, formatting, Luhn check, expiry validation, and cardholder auto-fill
