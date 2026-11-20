# CardNest - Agent & Contributor Guide

## How We Work (Read First)

1. **Always stop and ask.** You do not need to be overly autonomous or spend long runs figuring everything out alone. If anything is unclear, involves a design or style choice, or feels even slightly uncertain (small or trivial), stop and ask instead of guessing.
2. **Work piece by piece.** Never dump huge diffs or build an entire feature/screen in one go. Deliver small, reviewable increments (one section, layer, or component at a time) and pause for review before moving on.
3. **Persist decisions into docs.** Important decisions, constraints, and preferences discussed in chat must be written into the relevant `docs/` file so context is never lost between sessions or across different agents.
4. **Learn from manual edits.** The owner has a specific coding style and will manually edit generated code. Whenever manual edits are made, inspect the diff and update `docs/CODE_STYLE.md` with the observed style rules and preferences.
5. **Keep docs modular and concise.** Avoid giant monolithic docs. One small, focused file per topic or feature (`docs/features/*.md`).
6. **Search the web for up-to-date Android info.** Native Android APIs, Jetpack Compose, Material 3 Expressive, Navigation 3, Keystore, and security standards change fast and are often stale in model training data. Always verify current versions, APIs, deprecations, and best practices via web search instead of relying on memory.

---

## Project Overview

**CardNest (v2)** is a native Android payment-card vault built from scratch in **Kotlin + Jetpack Compose** (`applicationId = "app.cardnest"`, `.debug` suffix for debug builds).

Core product principles:
- **Opinionated & UX-first**: Focus on presenting cards cleanly and making checkout fast and frictionless, rather than complex distributed sync.
- **Offline-first, zero server**: No developer-owned backend (no Firebase, no accounts). Phase 1 ships with **zero `INTERNET` permission**.
- **Always encrypted at rest**: No unencrypted storage mode.
- **Multi-device via `.cardnest` files**: Local passphrase-encrypted export/import (SAF + Quick Share) with merge/tombstone support. Google Drive `appDataFolder` is planned as a Phase 2 add-on using the exact same encrypted vault format.

---

## Security Non-Negotiables

- **Local unlock**: Native `BiometricPrompt` (`BIOMETRIC_STRONG | DEVICE_CREDENTIAL`) backed by an `AndroidKeyStore` key wrapping a 256-bit DEK. No daily master password initially.
- **Export encryption**: Exported `.cardnest` files must always be encrypted with a user passphrase, never a short PIN.
- **No secrets in logs or backups**: Never log card numbers, CVVs, expiries, passphrases, or encryption keys.
- **Screen & clipboard protection**: Enable `FLAG_SECURE` by default (optional setting toggle) and mark copied card fields with `ClipDescription.EXTRA_IS_SENSITIVE` on Android 13+.
- **Read `docs/SECURITY.md`** before touching anything related to cryptography, Keystore, biometrics, auto-lock, or export/import.

---

## Code, Writing & Git Conventions

- **No em dashes**: Do not use em dashes in docs, UI copy, comments, or responses.
- **Commit messages**: Plain imperative sentence case, no prefixes (`feat:`, `chore:`, etc.).
  - Good: `Clear v1 codebase for v2 rebuild`
  - Bad: `chore: clear v1 codebase for v2 rebuild`
- **Code style**: Follow `docs/CODE_STYLE.md` strictly.
- **Testing**: Write unit tests for pure logic (crypto codecs, card BIN detection/formatting/validation, vault merging).
- **Comments**: Avoid huge inline comment blocks. Put design explanations and specs in `docs/`.

---

## Documentation Map

Read only the doc(s) relevant to the current task:

- `docs/CODE_STYLE.md`: Living Kotlin/Compose style guide & owner preferences.
- `docs/ARCHITECTURE.md`: Tech stack, package layout, data flow, and key decisions.
- `docs/SECURITY.md`: Cryptography, Keystore parameters, `.cardnest` file format, threat model.
- `docs/ROADMAP.md`: High-level progress tracker & index of features.
- `docs/design/DESIGN_SYSTEM.md`: Visual language, colors, typography, card aesthetics, motion.
- `docs/features/`: One short spec + progress checklist per feature.
