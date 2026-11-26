# Roadmap & Feature Index

High-level progress tracker for CardNest v2. Each feature links to its focused spec and checklist in `docs/features/`.

Status legend: `Not Started` | `Early Draft` | `Spec Ready` | `In Progress` | `Done`

---

## Foundation

| Milestone | Status | Doc / Reference |
| :--- | :--- | :--- |
| Clean-slate `v2` branch | Done | Commit `53fe4f4` |
| Agent & contributor guide | Done | `AGENTS.md` |
| Architecture & tech stack | Done | `docs/ARCHITECTURE.md` |
| Security & `.cardnest` crypto spec | Done | `docs/SECURITY.md` |
| Living code style guide | Done | `docs/CODE_STYLE.md` |
| Visual design system & card aesthetics | Early Draft | `docs/design/DESIGN_SYSTEM.md` (rough initiator; mobile designer UX TBD, heavy iteration expected) |
| Fresh Gradle & Android project scaffold | Done | `app/build.gradle.kts` |
| Modern minimal app icon redesign | Not Started | Temporary placeholder icon used in initial scaffold |

---

## Phase 1: Core Offline Vault (`v2.0`, zero `INTERNET` permission)

| # | Feature | Status | Spec |
| :--- | :--- | :--- | :--- |
| 1 | Vault Lock & Session | In Progress | `docs/features/vault-lock.md` (security & lifecycle done; UI & motion polish scheduled with Wallet Stack) |
| 2 | Card Wallet (Home) | Spec Ready | `docs/features/card-wallet.md` |
| 3 | Card Detail & Checkout UX | Spec Ready | `docs/features/card-detail.md` |
| 4 | Card Editor (Add & Edit) | Spec Ready | `docs/features/card-editor.md` |
| 5 | Backup & Multi-Device Transfer (`.cardnest`) | Spec Ready | `docs/features/backup-transfer.md` |
| 6 | Settings & App Controls | Spec Ready | `docs/features/settings.md` |

---

## Phase 2: Future Add-Ons (Post-`v2.0`)

| Feature | Status | Notes |
| :--- | :--- | :--- |
| Google Drive `appDataFolder` backup/sync | Planned | Plugs into Phase 1 `BackupCodec` + `VaultMerger` |
| Popular Indian card brand-inspired artworks | Planned | Plugs into sealed `CardAppearance` type (e.g. HDFC, ICICI, SBI, Axis, Amex, OneCard variants) |
| Offline Card Scan (NFC EMV tap-to-read / OCR) | Planned | Tap contactless card to auto-fill number & expiry offline |
