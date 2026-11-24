# Feature 2: Card Wallet (Home)

## Goal

Serve as the root screen of CardNest with zero wasted navigation chrome, presenting cards as a tactile overlapping wallet stack that makes finding and opening the right card at checkout instant.

---

## Navigation & Structural Layout

- **Zero bottom tab bar**: Home is the root destination (eliminating v1's near-empty `Add Card` tab).
- **Minimal top header**: Clean, quiet collapsing title (`CardNest` or `Wallet`), leaving maximum vertical space for the card stack.
- **Bottom M3 Expressive Floating Toolbar + Detached `+` FAB**:
  - Anchored in the bottom thumb zone for comfortable one-handed use on large phones.
  - Floating toolbar actions: **Search**, **Lock now**, and **Settings**.
  - Detached primary **`+` FAB**: Opens the Card Editor to add a new card.
  - Gently hides or tucks away when scrolling deep through cards (or stays unobtrusive above navigation bar insets).

---

## Card Presentation: Overlapping Wallet Stack

- **Physical overlapping stack**: Cards overlap cleanly like a real wallet, exposing each card's clean top band (`Issuer | Nickname` + `Credit/Debit )))`) while displaying the foremost card in full (`1.586:1`).
- **Tactile depth & motion**:
  - Layered elevation shadows between cards so every card feels like a physical slab resting over the next.
  - Tapping any card in the stack triggers a smooth spring-driven **shared-element expansion** into the Card Detail screen.
  - Scroll/fanning physics and stack ordering (e.g. most-used card exposed at the bottom in thumb reach vs. top-first) will be refined directly on real Android hardware for best feel.
- **Default masking**: Card numbers on Home are **masked by default** (`•••• •••• •••• 4821` / `•••• •••••• 18431`), toggleable in Settings.

---

## Sorting, Filtering & Search

- **Automatic recency sorting**:
  - Sorted descending by `max(usedAt, modifiedAt)`.
  - Copying any field on Card Detail updates `usedAt` (properly persisted inside the encrypted vault snapshot), so frequently used checkout cards naturally stay most accessible.
  - No `Pinned / Favorite` feature (intentionally omitted to keep the wallet clean).
- **Smart auto-hiding filter chips**:
  - M3 Expressive shape-morphing chips (`All`, `Credit`, `Debit`, `Prepaid`).
  - Automatically hidden when the wallet contains only a single card type or fewer than 4 cards, keeping small wallets clutter-free.
- **On-demand Search**:
  - Triggered from the Floating Toolbar's Search action (does not permanently occupy top screen space).
  - Live client-side matching across: Issuer, Nickname, Cardholder Name, Payment Network, Card Type, Card Number (last 4 or full), and Notes.
  - Search results smoothly transition to a clear scannable view (with a clean "No matching cards" empty state when empty).

---

## Expiry Status & Empty States

- **Expiry warnings**:
  - Detect cards that are **expired** or **expiring within 60 days**.
  - Keep card faces clean (no bright UI warning pills slapped onto cards); surface a subtle, tasteful indicator (refined on-device, with full details on the Card Detail screen).
- **Empty Wallet state** (0 cards):
  - Calm, minimal M3 Expressive empty state with two clear actions: **Add Card** and **Import `.cardnest` Backup**.

---

## Edge Cases

- **1 to 2 cards**: Stack gracefully displays cards cleanly without awkward empty overlap gaps.
- **Duplicate Issuer + Nickname**: Still distinguishable via custom card artwork/color mix and quick peek/detail tap.
- **Returning from Card Detail / Editor**: Scroll position and active filter/search state stay preserved seamlessly via Navigation 3 back stack.
- **Locking from Home**: Tapping **Lock** in the floating toolbar immediately clears the session DEK and routes to the Lock screen.

---

## Implementation Checklist

- [ ] `WalletViewModel` (recency sort with `usedAt`, type filter chips visibility logic, live search across all fields, expiry status computation)
- [ ] Overlapping Wallet Stack composable with layered slab shadows & spring physics
- [ ] Shared-element transition between Wallet Stack and Card Detail
- [ ] M3 Expressive Floating Toolbar (`Search`, `Lock`, `Settings`) + detached `+` FAB
- [ ] On-demand Search overlay / bar
- [ ] Empty Wallet state (Add Card / Import Backup)
- [ ] Unit tests for card sorting, search matching, filter chip visibility, and expiry-window calculation
