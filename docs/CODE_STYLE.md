# Code Style Guide

This is a living document. Whenever the owner manually edits generated code or states a style preference in conversation, inspect the diff and update this file so all agents stay consistent.

## Formatting & Indentation

- **Indentation**: 2 spaces for Kotlin, Gradle (`.kts`), and XML files *(seeded from v1; update if changed)*.
- **No em dashes**: Never use em dashes in comments, UI copy, or documentation.

## Kotlin & Compose Habits

- **Keep comments minimal**: Avoid big inline comment blocks. Explain non-obvious constraints or architectural choices in `docs/`.
- **State & UDF**: Keep state owned by repositories/ViewModels as read-only `StateFlow`s. Avoid top-level global mutable state or global callback registries.
- **Small, composable pieces**: Keep screens and components small and focused. Prefer splitting helper composables cleanly rather than building giant monolithic functions.
- **Pure logic stays framework-free**: Keep card BIN detection, formatting, validation, crypto codecs, and vault merging in pure Kotlin so they are easy to unit test.

## Git

- **Commit messages**: Plain imperative sentence case, no conventional-commit prefixes (`feat:`, `chore:`, etc.).
  - Example: `Clear v1 codebase for v2 rebuild`
