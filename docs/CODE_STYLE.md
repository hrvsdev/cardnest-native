# Code Style Guide

This is a living document. Whenever the owner manually edits generated code or states a style preference in conversation, inspect the diff and update this file so all agents stay consistent.

## Formatting & Layout

- **Indentation**: 2 spaces for Kotlin, Gradle (`.kts`), and XML files.
- **No hard line-length limit**: Do not artificially wrap lines to hit 100/120 chars when single-line layout is cleaner.
- **No em dashes**: Never use em dashes in comments, UI copy, or documentation.
- **Single-line headers for functions & container composables (with body / children)**:
  - Keep parameter lists on a single line for functions with a `{ ... }` body (e.g. `fun CardNestTheme(darkTheme: Boolean = ..., dynamicColor: Boolean = true, content: @Composable () -> Unit) {`).
  - Keep arguments on a single line for composables with a trailing `{ ... }` children block (`Scaffold`, `Column`, `Row`, `Box`, etc.), with inline `Modifier` chains and no trailing comma. Multi-line arguments above an indented body look cluttered.
  - Omit redundant named argument labels on single-line container composables when the argument types are self-evident (e.g. `Column(Modifier.fillMaxSize().padding(24.dp), Arrangement.Center, Alignment.CenterHorizontally) {`).
- **Multi-line arguments for leaf calls (no body / children)**:
  - Multi-line arguments (one per line, with trailing comma and named arguments where helpful) are preferred for leaf composables and non-block calls (e.g. `Text(...)`, `window.setFlags(...)`, `MaterialExpressiveTheme(...)`).
  - All-or-nothing wrapping: either put all arguments on one line or put each argument on its own line. Never half-wrap multiple arguments onto a single inner line.
- **Single-line calls in fluent builder chains**: Keep arguments on a single line for each step of a multi-line builder chain (e.g. `KeyGenParameterSpec.Builder(a, b)\n  .setUserAuthenticationParameters(x, y)\n  .build()`), with no trailing comma.
- **Single-line multi-condition `when` branches**: Keep multiple conditions for a `when` branch on one line (`is A, is B -> ...`) with no trailing comma.
- **Blank lines for visual breathing room**:
  - Add blank lines around multi-line blocks (`if`, `when`, multi-line calls, including nested `if` blocks before `continue`/`return`) and between sibling multi-line composables.

## Kotlin & Compose Habits

- **Prefer `when` over chained `if` returns**: Use a `when` expression instead of sequences of `if (...) return ...` statements for ordered condition matching.
- **Extract large lambdas in operator chains**: Avoid burying `.stateIn(...)` or other chained operators below a large inline `combine { ... }` lambda; extract a private helper function (`combine(a, b, ::buildUiState).stateIn(...)`).
- **Keep screen files focused**: Split host/orchestration logic from individual screens, and keep each real screen in its own file once built out.

- **Keep comments minimal**: Avoid big inline comment blocks. Explain non-obvious constraints or architectural choices in `docs/`.
- **State & UDF**: Keep state owned by repositories/ViewModels as read-only `StateFlow`s. Avoid top-level global mutable state or global callback registries.
- **Small, composable pieces**: Keep screens and components small and focused. Prefer splitting helper composables cleanly rather than building giant monolithic functions.
- **Pure logic stays framework-free**: Keep card BIN detection, formatting, validation, crypto codecs, and vault merging in pure Kotlin so they are easy to unit test.

## Git

- **Commit messages**: Plain imperative sentence case, no conventional-commit prefixes (`feat:`, `chore:`, etc.).
  - Example: `Clear v1 codebase for v2 rebuild`
