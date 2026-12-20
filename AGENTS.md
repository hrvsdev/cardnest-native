# CardNest - Agent & Contributor Guide

## How We Work (Read First)

1. **Always stop and ask.** You do not need to be overly autonomous or spend long runs figuring everything out alone. If anything is unclear, involves a design or style choice, or feels even slightly uncertain (small or trivial), stop and ask instead of guessing. When direction is unsettled, state your exact plan before editing.
2. **Do not be a sycophant.** Never blindly agree with or rubber-stamp the owner's ideas. The owner can and will be wrong (bad UI/UX, flawed security, poor planning, or weak ideas). You are always expected to push back directly, explain trade-offs honestly, and correct them with better alternatives.
3. **Work piece by piece.** Never dump huge diffs or build an entire feature/screen in one go. Deliver small, reviewable increments (one section, layer, or component at a time) and pause for review before moving on.
4. **Continuously persist chat feedback into docs.** Whenever the owner states a preference, rule, rejection, constraint, or correction in conversation, update `AGENTS.md` or the relevant `docs/` file in the same turn so nothing is lost between sessions or across different agents.
5. **Learn from manual edits.** The owner has a specific coding style and will manually edit generated code. Whenever manual edits are made, inspect the diff and update `docs/CODE_STYLE.md` with the observed style rules and preferences.
6. **Keep docs modular and concise.** Avoid giant monolithic docs. One small, focused file per topic or feature (`docs/features/*.md`).
7. **Search the web for up-to-date Android info.** Native Android APIs, Jetpack Compose, Material 3 Expressive, Navigation 3, Keystore, and security standards change fast and are often stale in model training data. Always verify current versions, APIs, deprecations, and best practices via web search instead of relying on memory.
8. **Always use the `browse` MCP tool for browser tasks, and never build visual UI blind.** Do not use the built-in browser when the `browse` MCP tool is available. For Android UI, visually inspect real rendered screenshots (via `adb` on the connected physical device) across states, themes, and edge cases before ever reporting back. Never rely on code inspection alone for visual craft.
9. **Design natively for mobile with real Material 3 Expressive (`1.5.0`) APIs.** Never lazily port a web/desktop layout to mobile, and never hand-roll generic flat `Box` pills/chips disguised as "expressive". Use genuine Material 3 Expressive components, `MotionScheme.expressive()`, connected `ButtonGroup` / `ToggleButton` neighbor-push physics, `FloatingToolbar`, `MaterialShapes` morphing, and real tactile/gesture-driven animation with obsessive attention to detail.
10. **Verify significant work with a separate subagent, and collaborate with `gpt-6.3-astra` for UI design, evaluating findings critically.** For any significant implementation increment, run an independent verification subagent to review correctness, security, edge cases, and code style before reporting back. Use `gpt-6.3-astra` (Codex) by default for UI design ideation/critique (preferred over Neon for visual design), cross-model code review, and blind visual critique of real Oppo Find X9 screenshots. Never blindly accept or try to please a reviewer subagent: it may lack product, release-state, or conversation context. Verify every finding against reality and reject false positives or irrelevant feedback explicitly.
11. **No unsolicited deprecations, legacy fallbacks, or migration shims.** Never add backward-compatibility aliases, `@JsonNames` shims, `@Deprecated` wrappers, or legacy fallbacks without first checking whether the code/format is actually shipped with real users and data. While CardNest v2 is unshipped with zero production users, rename and delete cleanly.

---

## Owner Context & Environment

- **Sole user & developer**: Uses CardNest across **2 physical Android devices** (primary flagship **Oppo Find X9** with high-grade linear haptics, running **Android 17** and **Android 15**), adding or editing cards roughly **once every ~2 months**.
- **Dev environment**: macOS with **Android Studio**; tests directly on physical devices (**no Android Emulator**). Make subtle, refined Android linear haptics a first-class detail on drag gestures and controls, never harsh or buzzy. Note on Oppo Find X9 / ColorOS (`CPH2797`, verified via `dumpsys vibrator_manager` and owner feel-testing): ColorOS exposes `VibratorInfo` with `capabilities = [ON_CALLBACK, PERFORM_CALLBACK]` (`hasAmplitudeControl = false`), `supportedPrimitives = []`, and `supportedEffects = []`. As a result, `VibrationEffect.Composition` (`PRIMITIVE_LOW_TICK` / `PRIMITIVE_TICK` / `PRIMITIVE_CLICK`) is unsupported on-device; `VibrationEffect.createPredefined(EFFECT_TICK)`, `SEGMENT_TICK` (26), `GESTURE_THRESHOLD_ACTIVATE` (23), and `TOGGLE_ON` (21) fall back to a generic 10ms buzz (`Step=10ms, amplitude=-1.00`); `SEGMENT_FREQUENT_TICK` (27), `GESTURE_THRESHOLD_DEACTIVATE` (24), and `TOGGLE_OFF` (22) are dropped (`ignored_unsupported`); `VIRTUAL_KEY` (1), `KEYBOARD_TAP` (3), `KEYBOARD_PRESS` (7), `KEYBOARD_RELEASE` (8), `GESTURE_START` (12), `GESTURE_END` (13), and `CONFIRM` (16) all map to `OplusPrebakedSegment{mEffectId=1, mWaveformId=2, mDuration=45}`; and `CLOCK_TICK` (4), `CONTEXT_CLICK` (6), and `TEXT_HANDLE_MOVE` (9) map to `OplusPrebakedSegment{mEffectId=0, mWaveformId=1, mDuration=35}` (too strong when fired repeatedly). Crucially, even though ColorOS reports `hasAmplitudeControl = false`, standard `VibrationEffect.createOneShot(1..12ms, amplitude)` with `USAGE_TOUCH` is intercepted by ColorOS and mapped directly to the lighter O-Haptics micro-tick `OplusPrebakedSegment{mEffectId=68, mWaveformId=7, mDuration=30}`, scaling `mEffectStrength` linearly from `800` (at `amp <= 85`) up to `2400` (at `amp = 255`). Any continuous-drag haptic strategy on Find X9 must verify third-party app behavior and be feel-tested on-device.
- **Taste & visual bar**: Reference `ui-feed.dev`, `mkdir.directory`, `kshv.me`, and `gradii.kshv.me` for craft, restraint, and material honesty. Avoid generic internet/Dribbble card templates and AI-slop glass boxes/pills. Think like Apple (strictly curated options over noisy raw controls). Mobbin MCP is installed for real Android app UX/screen pattern references.
- **Design status**: Everything in `docs/design/` is an early exploratory starting point, not fixed, and open to complete redesign as we iterate on real Android hardware.

---

## Project Overview

**CardNest (v2)** is a native Android payment-card vault built from scratch in **Kotlin + Jetpack Compose** (`applicationId = "app.cardnest"`, `.debug` suffix for debug builds).

Core product principles:
- **Opinionated & UX-first (do one thing greatly, not bare-bones minimal)**: Focus deeply on presenting cards and making checkout fast and frictionless, rather than wasting complexity on realtime server sync.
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
- `docs/design/UI_CRAFT_PRINCIPLES.md`: Core craft philosophy for non-boring, showcase-worthy UI and motion (read before any UI work).
- `docs/design/DESIGN_SYSTEM.md`: Visual language, colors, typography, card aesthetics, motion.
- `docs/features/`: One short spec + progress checklist per feature.
