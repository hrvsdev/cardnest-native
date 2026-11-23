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
| Fresh Gradle & Android project scaffold | Not Started | `app/build.gradle.kts` |

---

## Phase 1: Core Offline Vault (`v2.0`, zero `INTERNET` permission)

| # | Feature | Status | Spec |
| :--- | :--- | :--- | :--- |
| 1 | Vault Lock & Session | Spec Ready | `docs/features/vault-lock.md` |
| 2 | Card Wallet (Home) | Not Started | `docs/features/card-wallet.md` |
| 3 | Card Detail & Checkout UX | Not Started | `docs/features/card-detail.md` |
| 4 | Card Editor (Add & Edit) | Not Started | `docs/features/card-editor.md` |
| 5 | Backup & Multi-Device Transfer (`.cardnest`) | Not Started | `docs/features/backup-transfer.md` |
| 6 | Settings & App Controls | Not Started | `docs/features/settings.md` |

---

## Phase 2: Future Add-Ons (Post-`v2.0`)

| Feature | Status | Notes |
| :--- | :--- | :--- |
| Google Drive `appDataFolder` backup/sync | Planned | Plugs into Phase 1 `BackupCodec` + `VaultMerger` |
| Popular Indian card brand-inspired artworks | Planned | Plugs into sealed `CardAppearance` type (e.g. HDFC, ICICI, SBI, Axis, Amex, OneCard variants) |
| Offline Card Scan (NFC EMV tap-to-read / OCR) | Planned | Tap contactless card to auto-fill number & expiry offline |
