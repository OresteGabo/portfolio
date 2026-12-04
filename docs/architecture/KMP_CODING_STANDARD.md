# KMP coding standard

This standard follows INZIRA's existing architecture and preserves its financial, document, storage and UI contracts. It applies to handwritten Kotlin in `core`, `app/shared` and `app/androidApp`, including test and native source sets. It is not a request for a new architecture or a maximum file size.

## Formatting and visual structure

- Use UTF-8, four spaces, a final newline and a 120-column layout target. Let the pinned ktfmt 0.65 Kotlin Lang configuration resolve wrapping consistently; long string literals and regular expressions may exceed the layout target.
- Put independent statements on separate lines. Expand compressed loops, branches, `try`/`catch` blocks and builder chains. Keep required Kotlin semicolons when the grammar needs them.
- Break complex conditions at logical boundaries, indent continuations consistently and preserve short-circuit evaluation order. Parentheses should make mixed `&&` / `||` intent clear.
- Prefer explicit imports for project types and ordinary Kotlin/common APIs. Preserve aliases. Existing cohesive Compose DSL and test-assertion import families may remain grouped. Platform interop may use a namespace wildcard when resolving a large family of generated Foundation/UIKit extension symbols would otherwise obscure the operation; do not mechanically change imports without compiling the native target.
- Keep related state, entry points and private operations together. Avoid formatting exceptions based only on a file's size or because a test used compressed syntax.

Generated or vendored sources are owned by their generators or upstream source, not the handwritten formatter. Exclude `*.generated.kt` and `app/shared/src/commonMain/kotlin/androidx/compose/material/icons/**`; retain generator integrity and compilation checks. Handwritten translation tables are included: their literal values, interpolation and encounter order must remain intact. Do not edit generated legal text independently of `docs/legal/content.json` and `scripts/generate_legal.py`.

## Decomposition and dependency direction

- Preserve the module direction `androidApp → shared → core`. Core rules must not depend on Compose, lifecycle, app feature implementations or native Android/iOS APIs. Follow the [package guide](PACKAGE_GUIDE.md) and its existing ownership checks.
- Let an entry point describe a meaningful sequence: admit input, interpret records, calculate, assemble output or coordinate persistence. Extract a stage when it has a distinct invariant, change reason or useful independent test boundary.
- Keep related private helpers beside their owner. A cohesive state owner or native resource helper is useful; an arbitrary `Utils` file or a collection of one-line forwarding classes is not.
- Keep orchestration with its lifecycle owner. Shared ViewModels coordinate user intent, generation guards and feature state; composables render state and forward actions. Do not split state solely to reduce line count or introduce a generic reducer/DI framework.
- Use interfaces at real capability boundaries. Prefer existing constructor/factory injection and composition over one-interface-per-class scaffolding or inheritance for implementation reuse.

## Naming, values and compatibility

- Name operations for their domain result and effect: reading a snapshot, validating a proposal, recording a purchase or publishing state are different operations.
- Keep financial distinctions visible in internal names: quantity, unit price, face value and cash cost; fraction versus percentage; gross versus net; realized versus unrealized; scheduled versus received. Do not rename established external fields to impose a new vocabulary.
- Use condition names for booleans. Where a string controls internal routing rather than external data, prefer a private enum or sealed type when the set is closed and meaningful.
- Use private/internal typed intermediate records when several steps share admitted fields or outcomes. Distinguish invalid, excluded, missing and usable values where the workflow already distinguishes them. Keep `JsonRecord` / `JsonList` at established external compatibility boundaries.
- Prefer immutable snapshots and `val`; expose read-only state where callers do not own mutation. Avoid repeated ambiguous `Pair` fields or repeated JSON lookups when named values clarify the operation.
- Public parameter names/defaults, serialized names, JSON field order, database/storage keys, route keys and native entry points are contracts. Rename an implementation local when useful; do not rename a wire/storage field or broaden validation as incidental cleanup.
- Name non-obvious bounds, tolerances and model assumptions. Precompile reused regexes with their original expressions and options. Do not turn different bond/share, document or formatting policies into one flag-heavy generic helper.
- Use enums for application-owned closed choices (document kinds, transaction kinds, lifecycle states and UI destinations). Decode external strings once with an explicit nullable lookup; retain each boundary's established case/whitespace and unknown-value policy. Comparing two failed lookups must never establish identity.
- New enums crossing JSON, native-message or saved-state boundaries declare stable `wireValue`, `code` or `savedKey` values. Serialize those values, with contract tests for the existing strings. Existing persisted enum names remain compatibility contracts until explicitly migrated.
- Keep read vocabularies separate from write permissions: recognizing a legacy cancelled status does not authorize saving it. Use explicit write subsets rather than automatically admitting every enum entry. Presentation-only filters such as `ALL` are not domain statuses.
- Keep open identifiers, arbitrary supported currency data, server-driven categories, file/URI/MIME identifiers and translated labels as data. Use a typed value object when an open identifier needs invariants; do not create an enum per arbitrary JSON field or silently map unknown input to a valid financial choice.

## Financial and parsing rules

- Preserve arithmetic grouping, source-record order, rounding stage and existing tolerances during refactoring. Decimal money primitives, compatibility `Double` values and parser rounding rules are different boundaries; do not substitute one for another merely for consistency.
- Unknown amounts or prices are not automatically zero. Preserve existing fallback/sentinel rules explicitly until a separate reviewed behavior change defines their replacement.
- Keep document acquisition, text extraction, interpretation, validation, review and persistence with their respective owners. A parser creates a proposal; recognizing its layout does not authenticate a PDF or authorize a financial mutation.
- Keep original source values and supported grammar. Date repairs, duplicate-label precedence, missing/warning order and contract matching can affect financial acceptance; characterize them before changing them.
- Document uncertainty instead of inventing coupon, tax, auction-date, currency, fee or market conventions. Public data and personal allocation are different facts.

## Coroutines, failures and native ownership

- Give work a lifecycle owner and preserve structured concurrency. Retain `ensureActive()` checks in long calculations, between extraction stages and before publishing a completed result.
- Rethrow `CancellationException` at ordinary suspending recovery boundaries. Preserve 401/session rejection as authorization failure rather than an optional-data fallback. Do not mechanically replace an intentionally postcommit cleanup boundary until its recovery contract has been reviewed.
- Separate required data from optional enrichment. A failure to load optional quotes, notices or history must be evaluated against the established screen/cache contract; avoid a new universal error framework.
- Preserve original causes where the error contract supports them, and keep user messages free of technical details and financial document contents. Do not log raw PDF text, credentials, cookies or account balances for formatting/debugging convenience.
- Native adapters own resource acquisition, security-scoped access, permissions, native buffers/renderers and release. A shared pure policy may determine limits; it does not own native lifetimes. Close resources in `finally` and maintain established temporary-file deletion boundaries.

One current behavior requires a separate decision: `AccountPortfolioCache.read` rejects the entire saved snapshot if its optional cached quote board fails `EquityQuoteCache.sanitize`. A device clock moved earlier than the board's publication date can trigger this even when identity and saved holdings are otherwise valid. Whether to discard only the quotes is a product/security recovery policy change; this standard does not silently implement it.

## KMP dates, locales and platform code

- Keep reusable business logic in `commonMain` and native APIs in their leaf source sets. Use ordinary interfaces or the repository's existing expect/actual ports where they provide the required capability; do not add expect/actual for standard-library operations.
- Keep JVM/Android shared actual implementations under the existing `jvmShared` arrangement. Compile all configured affected targets when changing a shared declaration or import.
- Distinguish ISO date-only records, Rwanda market-day calculations and a device-local display timestamp. They intentionally have different owners. Never normalize all timestamps through the device timezone or turn display-localized text into API fields, route keys or sortable values.
- State fixed parser grammar/English month assumptions and model placeholders where they matter. A translated UI does not imply support for translated financial PDFs.

## Comments and documentation

- Explain why an unusual rule exists: rounding remainders, coupon-before-maturity ordering, generation guards, retained original bytes, format-specific repairs or deferred cleanup after commit.
- Use KDoc for non-obvious public/internal contracts, invariants and ownership. Keep a short local comment at the ordering constraint it protects. Avoid narrating obvious syntax or adding a comment to every small helper.
- Flag uncertain behavior as a review question with a concrete function/record example. A characterization test records current behavior; it does not approve the policy forever.
- Document architecture decisions and current ownership in the existing architecture/quality documents. Keep historical audit results labelled as historical rather than silently replacing them with a new run's numbers.

## Tests and verification

- Use common tests for shared financial, parsing, mapping and state behavior. Use native tests for platform acquisition, OCR, security/resource lifetime and interop. Use deterministic synthetic inputs and existing fixtures; do not use live accounts or new real financial files as test data.
- Characterize externally observable outcomes before risky extraction. Include malformed/empty input, duplicate handling, financial boundaries, cancellation, stale-result rejection and recovery where relevant.
- For a mechanical format pass, preserve literals and runtime tokens, inspect the diff and use the same test/compilation gates. Do not regenerate report/screenshot/reference expectations to conceal a refactoring regression.
- Run the repository's pinned formatter check, `python3 scripts/check-kmp-packages.py`, applicable unit/native tests and affected KMP compilation. UI changes also require the relevant semantics/layout/navigation checks and existing golden inventory checks.
- Report exact executed checks, remaining warnings and unavailable/manual checks. Compilation is not a physical-device test, a screenshot inventory check is not visual verification, and static cleanup is not a measured performance gain.

The formatter is development tooling only. Keep its version/configuration pinned and its generated/vendored exclusions centralized; it must not become an application runtime dependency. CI should check the same style that the local write command applies rather than maintain a second set of formatting rules.

With the project's JDK 21 selected through `JAVA_HOME`, use:

```sh
python3 scripts/format-kmp.py --check
python3 scripts/format-kmp.py --write
python3 scripts/format-kmp.py --self-test
```

The wrapper includes all handwritten Kotlin source/test sets and the selected KMP Gradle scripts. It verifies the pinned formatter artifact, restores source string-literal text and compares parsed Kotlin structure/imports before writing any file. `--self-test` exercises the formatter guard's own regression cases; it does not replace compilation or application tests. A rejected file must be investigated rather than skipped. Formatting does not remove unused imports or introduce a separate application dependency. Native compilation and behavioral tests remain required after the mechanical checks.
