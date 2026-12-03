# INZIRA KMP engineering

For work in `core`, `app/shared`, `app/androidApp` and their KMP Gradle configuration:

- Follow [the coding standard](docs/architecture/KMP_CODING_STANDARD.md) and [package ownership](docs/architecture/PACKAGE_GUIDE.md). Keep the existing module direction and constructor/factory injection conventions.
- Use `JAVA_HOME` for the project's JDK 21, then `python3 scripts/format-kmp.py --check`. Apply layout with `--write`; the pinned runner preserves literals and rejects structural changes. Its `--self-test` checks the guard itself.
- Keep generated legal/icon source with its generator. Include handwritten translations and tests in formatting; preserve translation keys, values and template priority.
- Keep financial/parsing rules in common code and native ownership in platform adapters. Public parameter names, wire/storage fields, route keys, numerical grouping, rounding and failure ordering are compatibility contracts.
- Prefer cohesive private stages and typed internal outcomes. Explain non-obvious ordering and recovery policy; do not create arbitrary utilities, interfaces or file-size limits.
- Characterize risky changes before refactoring. Run applicable unit/native/UI tests, affected target compilation, package checks and lint. Never claim an unexecuted check passed or regenerate expectations solely to hide a failure.
- Preserve unrelated pending work. KMP cleanup does not authorize backend, website, deployment, dependency-upgrade or financial-policy changes.

The more specific [app instructions](app/AGENTS.md) also apply under `app/`.
