# CardNest

A native Android payment-card vault built with Kotlin and Jetpack Compose (`app.cardnest`, `.debug` for debug builds). It aims to feel like a crafted physical object while making checkout fast.

- **Offline-first, zero server**: No developer backend or accounts. Phase 1 ships with zero `INTERNET` permission; devices sync through passphrase-encrypted `.cardnest` files.
- **Encrypted at rest**: Single AES-256-GCM encrypted DataStore file (no Room boilerplate for a tiny dataset) plus a separate non-sensitive Preferences DataStore.
- **Lean stack**: `minSdk = 33`, Jetpack Compose + Material 3 Expressive, manual DI (`AppContainer`), pure Kotlin domain/crypto logic with unit tests.
- **Release state**: v2 is unreleased, so v2 formats and internal APIs can be renamed or deleted cleanly without shims. A few family/friends use v1 on `app.cardnest`, so v2 launch handles v1 upgrade safely (see `docs/ROADMAP.md`).

The owner is the primary user and developer and tests directly on physical Android phones, mainly an Oppo Find X9 (no emulator). Visual UI work is verified on real device screenshots, not from code alone.

Preferences: honest pushback over agreement, no em dashes, and plain imperative sentence-case commit messages (no `feat:`/`chore:` prefixes).

Read what fits the task:
- `docs/ROADMAP.md`: Product north star, active work, and unbuilt feature behavior.
- `docs/DESIGN.md`: Visual taste, Card Studio exploration, and settled card choices.
- `docs/SECURITY.md`: Security promises, encryption model, and threat boundaries.
