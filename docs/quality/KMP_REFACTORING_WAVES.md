# Whole-project KMP refactoring waves

This report records a pre-commit verification checkpoint. Refer to Git history for the subsequent commit state.

This workflow pass is followed by [project-wide standardization](KMP_STANDARDIZATION_REVIEW.md). File sizes and verification counts below describe the earlier point in time; use the newer report for the final formatting scope and checks.

Reviewed 3 December 2026. This continues the [initial cross-project pass](KMP_PROJECT_REFACTOR_REVIEW.md) and retains all earlier uncommitted changes. This report describes the subsequent deeper workflow refactorings, rather than relabelling the earlier work as new.

## Repository map and priorities

The repository was mapped across Gradle modules, production/test source sets, package ownership, handwritten function size/line density and existing regression gates. Detailed review followed real call sites and tests, not just file length.

| Area | Actual owner and conventions | Highest-impact work selected |
| --- | --- | --- |
| Financial rules | `core/commonMain/investments`; decimal primitives have JVM/Android and iOS actuals | Monthly simulator state, coupon/maturity/purchase ordering, cash-flow and fee analysis |
| Financial documents | Core document-family dispatcher and format-specific parsers | Separate raw interpretation, typed intermediate values, admission and JSON assembly |
| Networking | `core/network`, shared Ktor contracts and native engines | Earlier cookie/session/path/body extraction retained; no additional transport layer needed |
| App state and workflows | Shared Compose state, ViewModel facade, constructor/factory injection | Earlier account assembly/startup-state improvements retained; guest import/backup transaction decomposition added |
| Local persistence | Guest schema/repository and platform secure storage ports | Keep durable journal/rollback ownership apart from untrusted archive admission and byte lifetime |
| Reports | Common vector PDF renderer, complete portfolio and annual report writers | Ordered report chapters, explicit formatter operations and attached-data assembly |
| Native capabilities | Android and iOS leaf source sets; Swift host/extensions outside Gradle | Shared OCR policy retained; duplicate iOS bounded-file loops consolidated without moving native APIs into commonMain |
| UI/hosts/builds | Shared Compose, Android host, Xcode host/extensions; current module graph | Preserve appearance, navigation, target support and dependency versions; verify compatibility rather than introduce new frameworks |

The strategy remained incremental: characterize current behavior, refactor one cohesive responsibility, run its tests, then continue. Existing generated legal/icon data and declarative translations were not mechanically split. The optional Ktor starter, production Spring backend and website were not modified. No module, dependency or serialization migration was introduced.

## Wave 1 — Projections and investment analysis

[InvestmentProjection.kt](../../core/src/commonMain/kotlin/dev/orestegabo/portfolio/investments/InvestmentProjection.kt) now separates:

- Assumption admission and fixed calculation setup.
- Calendar/lot construction and existing modeled auction cycles.
- Coupon dispatch and explicit schedule interpretation.
- Per-calculation mutable ledger state and auction results.
- Monthly JSON row construction and encounter-ordered summary/milestones.

Private `ProjectionSetup`, `ProjectionCalendarMonth`, `ProjectionAuction` and `ProjectionLedger` replace positional/implicit internal context without changing external JSON or public parameters/defaults. Cancellation is still checked once per projection month. Coupon payment → maturity redemption → auction funding → row publication order, mathematical grouping, original fallbacks, default assumptions and rounding are retained.

[InvestmentInsights.kt](../../core/src/commonMain/kotlin/dev/orestegabo/portfolio/investments/InvestmentInsights.kt) separates per-purchase cash-flow admission, issue collection and monthly/currency bucketing. Bond and share fee interpretation stay distinct. Private typed outcomes preserve the important difference between excluded records, invalid records and usable principal with incomplete coupons. Sorting and issue encounter order remain unchanged.

Nine new common tests cover cash-flow ordering, future actual lots, explicit empty schedules, fractional purchase-minimum behavior, milestone encounter order, principal retention and fee/issue boundaries. Existing financial tests and frozen reference outputs remain enabled.

## Wave 2 — All remaining document formats and dispatch

- [BondDocumentRules.kt](../../core/src/commonMain/kotlin/dev/orestegabo/portfolio/investments/BondDocumentRules.kt): focused identity, financial terms, dates, investor allocation, coupon schedule and public issuance-summary operations. `InvestorAllocation` represents admitted values; three unsafe allocation assertions were removed after explicit nullable admission.
- [StatementDocumentRules.kt](../../core/src/commonMain/kotlin/dev/orestegabo/portfolio/investments/StatementDocumentRules.kt): `StatementPeriod`, `StatementRow` and `StatementLedger` distinguish period admission, raw ledger rows, purchase interpretation and non-purchase movements. Source row numbers and wrapped-column/contract handling stay intact.
- [BondApplicationDocumentRules.kt](../../core/src/commonMain/kotlin/dev/orestegabo/portfolio/investments/BondApplicationDocumentRules.kt): typed application terms, focused date and optional quote extraction.
- [DocumentParsing.kt](../../core/src/commonMain/kotlin/dev/orestegabo/portfolio/investments/DocumentParsing.kt): explicit family guard and dispatch flow, cached original patterns, readable parser identity/output assembly. Prior rounding/date/number changes remain intact.

Regexes were precompiled with the original expressions/options; numeric bounds, limits and warning rules were named without changing them. Capture conflict precedence, family rejection, date repair differences, missing values, warning order and JSON insertion order remain preserved. Seven new common characterizations supplement the unchanged frozen parser references. This wave did not extend accepted document grammars or supported-company mappings.

## Wave 3 — Guest imports, backup admission and durable replacement

[LocalGuestPortfolioRepository.kt](../../app/shared/src/commonMain/kotlin/dev/orestegabo/portfolio/investments/LocalGuestPortfolioRepository.kt) keeps the mutex, storage transactions, staging journal, rollback and old-file cleanup. Its import workflow now names kind/target admission, retained-original verification, duplicate/evidence repair and attachment. `GuestPdfKind` and `LoadedGuestWorkspace` remove string/Pair ambiguity internally.

New internal [GuestBackupArchive.kt](../../app/shared/src/commonMain/kotlin/dev/orestegabo/portfolio/investments/GuestBackupArchive.kt) owns untrusted archive/version/workspace admission, ordered ledger replay, file-manifest integrity and decoded-byte lifetime. Decoded buffers are registered before validating them and wiped in `finally`, including partially admitted archives and failed/cancelled staging. The repository still owns when durable state changes.

[GuestPortfolioSchema.kt](../../app/shared/src/commonMain/kotlin/dev/orestegabo/portfolio/investments/GuestPortfolioSchema.kt) now has named ledger, collection, pending-file and reference validation stages, with cached original regexes and named bounds. No stronger persisted-record rule was silently introduced.

Five new common tests protect validation-before-live-read/write, shared blobs, staging rollback, buffer wiping and postcommit cleanup/retry. Existing guest import, migration, ledger, isolation, repository and encrypted-backup tests remain intact.

## Wave 4 — Report structure and exact rendering

[PortfolioReport.kt](../../app/shared/src/commonMain/kotlin/dev/orestegabo/portfolio/investments/PortfolioReport.kt) and [AnnualReport.kt](../../app/shared/src/commonMain/kotlin/dev/orestegabo/portfolio/investments/AnnualReport.kt) now have short generation entry points and private writer owners. Named chapter methods retain the exact order of renderer mutations, pagination, heading numbering, calculations and archive construction. Receipt-row interpretation, rate formatting and long JSON chains are readable operations rather than compressed expressions.

Eight SHA-256 fingerprints were captured from the unchanged renderer using deterministic synthetic inputs: portfolio/annual reports × English/French × monthly/yearly goals. A common regression test fixes these expectations and runs on Android and iOS. The original fingerprints were not regenerated after the refactor. The fixtures include multiple currencies, pending bonds, sales, negative realized gains and manual/automatic coupon receipts. They protect the complete PDF bytes, not just selected labels.

Portfolio and annual cash formatters deliberately remain separate: their legacy unavailable-value and sign/rounding behavior differ. Consolidating them would change presentation policy. No report wording, layout or financial formula was redesigned.

## Wave 5 — Native bounded document reading

New iOS-only [IosDocumentBytes.kt](../../app/shared/src/iosMain/kotlin/dev/orestegabo/portfolio/investments/IosDocumentBytes.kt) consolidates the identical stream loop from the picker and shared-PDF receiver. It owns background dispatch, the 8 KiB buffer, cooperative cancellation, incremental byte limit, final copy and stream closure.

The picker still supplies PDF/backup limits and rejects an empty selection within the background read. The receiver still defers empty-file rejection to inbox admission. Security-scoped access, remote-URL rejection and deletion of only the system Inbox copy remain with their original callers. No universal file abstraction or Foundation dependency was added to commonMain.

Native tests characterize multi-chunk reads, empty/unreadable/oversized inputs, original-file retention and cancellation cleanup. Existing native PDF/OCR, preview, cryptography and receiver tests remain enabled.

## Cross-cutting results

| Concern | Improvements | Compatibility guard |
| --- | --- | --- |
| Formatting/scannability | Expanded multi-operation lines, loops and chains; focused stages; explicit imports where appropriate | Unchanged schemas, source/warning/record order and report hashes |
| Function size/responsibility | Simulator ledger/setup, per-format parser stages, archive admission vs durable replacement, report chapters | Characterization before extraction; no arbitrary file-length rule |
| Duplication | Shared native read loop, retained-original verification, cached pattern/bound definitions | Preserve intentionally different preview/OCR, bond/share and annual/current-report policies |
| Error/edge handling | Explicit excluded/invalid outcomes, byte ownership, named failure boundaries and invariant comments | Existing exception categories, cancellation and rollback/cleanup decisions retained |
| Type clarity | Private/internal domain-specific intermediate records instead of repeated ambiguous JSON/Pair plumbing | Public JSON, constructor/property order and serialization/storage contracts retained |
| KMP compatibility | Pure rules remain common; native file/resource code remains iOS/Android-specific | JVM/Android/Native compilation and executed common/native tests |
| Comments | Document flow order, simulator placeholders/offsets, ledger replay, complete-report policy and byte cleanup | Explain existing reasoning without inventing financial conventions |

Code became longer in physical lines where compressed statements were expanded. That is not a reduction in complexity by line-count assertion. Examples: projection 103→361, insights 118→230, bond/issuance 86→309, statement 63→198, application 40→106, guest repository 333→494 and schema 116→206. Private responsibilities became explicit; no arbitrary utility dump, inheritance framework or new public layer was introduced.

## Decisions requiring human review before changing behavior

These are retained legacy policies/ambiguities, not failures hidden by this refactor:

1. **Security catalogue:** the equity importer still has two identifier mappings, including the legacy shortened BOK code. Catalogue/alias expansion needs verified broker identifiers and compatibility decisions; see [the prior edge-case report](KMP_EQUITY_IMPORT_EDGE_CASES.md).
2. **Simulator dates:** `projectionMonthIndex` intentionally admits year/month rather than a full calendar date; modeled lots use day `05`, a placeholder. Tightening dates or presenting modeled dates as official would change behavior.
3. **Simulator funding/coupons:** the `.001` bid-boundary offset, purchase-charge contribution accounting and explicit-empty-schedule suppression are characterized. Financial owners should approve a policy change before these are altered.
4. **Parser grammar:** statement foreign-currency tokens are case-sensitive while other labels are not; numeric and month-name bond dates have different OCR repairs; bond/issuance redemption spellings and year windows differ. Harmonization needs format-specific compatibility fixtures.
5. **Error taxonomy/Unicode:** `DocumentParseException` still defaults to `not_bond_result` across families. Three issuance-date `!!` conversions remain after fixed digit-group captures; Unicode digit conversion and expected error behavior need explicit agreement before changing them to silent missing values.
6. **Backup compatibility:** ordinary load migrates legacy guest schemas, while restore admits only the current workspace schema. Accepting older archives is a migration feature, not a cleanup.
7. **Postcommit cleanup/cancellation:** restore treats old-file cleanup failures, including cancellation caught by the existing best-effort boundary, as deferred retry after a committed replacement. Changing propagation can change whether a completed restore appears to fail.
8. **Stored versus replayed ledger:** normal stored-ledger structural admission differs from full financial replay during backup restore. Tightening load requires a compatibility/recovery policy for existing saved data.
9. **Financial presentation:** annual/current reports differ around unavailable amounts and sign handling near rounded zero. A unified formatter needs an explicit presentation decision; all current report bytes remain frozen.

No new behavior is required for these decisions to remain visible and testable. Larger navigation/session composition owners remain candidates for future focused lifecycle/navigation work; they were not replaced with a new architecture as part of these workflow waves.

## Verification

All Gradle invocations used the existing local JDK 21 through `JAVA_HOME=/Users/muhirwagabooreste/Library/Java/JavaVirtualMachines/ms-21.0.9/Contents/Home`. No target, toolchain or dependency version changed. Logs under `/tmp` are local evidence, not durable CI artifacts.

### Characterization and wave gates

The initial combined baseline command was:

```sh
./gradlew :core:jvmTest --tests '*ProjectionWorkflowContractTest' \
  --tests '*InvestmentInsightBoundaryTest' --tests '*InvestmentInsightsTest' \
  --tests '*BondStatementParsingContractTest' --tests '*BondApplicationDocumentRulesTest' \
  --tests '*NativeEngineReferenceTest' \
  :app:shared:testAndroidHostTest --tests '*GuestBackupOrderingTest' \
  --tests '*EncryptedBackupTest' --tests '*GuestRepositoryContractTest' \
  --tests '*GuestPdfImportTest' --console=plain
```

**Passed in 9s** before the respective production changes. XML confirmed the new projection 6, insight 3, parser 7 and guest backup 5 tests ran and passed, alongside the existing selected suites. Log: `/tmp/inzira-waves-baseline.log`.

The synthetic report fingerprint capture initially used an empty expectation to obtain all eight original digests; that deliberate capture run failed. Expectations were then fixed, diagnostic printing removed and the unchanged renderers verified before decomposition. New native tests also initially needed an explicit `platform.Foundation.writeToURL` extension import; the missing import was corrected. The following baseline passed in **38s**:

```sh
./gradlew :app:shared:testAndroidHostTest --tests '*ReportRenderingContractTest' \
  :app:shared:iosSimulatorArm64Test --tests '*IosFileReadContractTest' \
  --tests '*IosPdfReceiverTest' --tests '*ReportRenderingContractTest' \
  -PiosTestDevice=CCCB8E2A-46A3-4F87-A9D2-BB6A1937BA2C --console=plain
```

Log: `/tmp/inzira-waves-native-report-baseline-final.log`. No original report digest was updated after source decomposition.

The first post-refactor focused gate passed in **34s**: projection/insight/financial/reference tests, statement/application parser tests, portfolio/annual report tests and native reader/report tests. Only then was the prepared bond/issuance sub-wave applied. Log: `/tmp/inzira-waves-first-verification.log`.

The complete core JVM/shared host/shared iOS gate after all workflow changes passed in **45s**:

```sh
./gradlew :core:jvmTest :app:shared:testAndroidHostTest \
  :app:shared:iosSimulatorArm64Test \
  -PiosTestDevice=CCCB8E2A-46A3-4F87-A9D2-BB6A1937BA2C --console=plain
```

Log: `/tmp/inzira-waves-second-verification.log`. Independent source reviews of the financial, guest, report and native stream changes found no actionable behavior differences.

### Final compilation, tests and static analysis

```sh
./gradlew :core:jvmTest :core:testAndroidHostTest :core:iosSimulatorArm64Test \
  :app:shared:testAndroidHostTest :app:shared:iosSimulatorArm64Test \
  :app:shared:compileKotlinIosArm64 :app:shared:compileKotlinIosSimulatorArm64 \
  :app:androidApp:assembleDebugAndroidTest :app:androidApp:lintDebug \
  -PiosTestDevice=CCCB8E2A-46A3-4F87-A9D2-BB6A1937BA2C --console=plain
```

**Passed in 1m 31s**, 192 actionable tasks (39 executed, 153 up-to-date). Log: `/tmp/inzira-waves-final-verification.log`.

One additional iOS-only test then exercised the consolidated helper's empty-selection and configurable backup-limit policies. The full shared iOS suite was rerun together with the existing synthetic Android native PDF/OCR selection:

```sh
ANDROID_SERIAL=emulator-5554 ./gradlew \
  :app:shared:iosSimulatorArm64Test :app:androidApp:connectedDebugAndroidTest \
  -PiosTestDevice=CCCB8E2A-46A3-4F87-A9D2-BB6A1937BA2C \
  -Pandroid.injected.device.serial=emulator-5554 \
  -Pandroid.testInstrumentationRunnerArguments.class=dev.orestegabo.portfolio.investments.NativePdfPolicyTest,dev.orestegabo.portfolio.investments.GuestPdfNativeTest \
  --console=plain
```

**Passed in 1m 16s**, including actual iOS test compile/link/execution and all four selected Android tests. The Android reference emulator name was explicitly verified before disabling its Wi-Fi/data for local-only import tests. Both test devices were disposable simulators/emulators; no physical phone was used. Log: `/tmp/inzira-waves-native-final.log`.

Final XML totals:

| Suite | Tests | Failures / errors / skips |
| --- | ---: | ---: |
| Core JVM | 231 | 0 / 0 / 0 |
| Core Android host | 229 | 0 / 0 / 0 |
| Core iOS simulator | 228 | 0 / 0 / 0 |
| Shared Android host | 653 | 0 / 0 / 0 |
| Shared iOS simulator | 686 | 0 / 0 / 0 |
| Selected Android native PDF/OCR instrumentation | 4 | 0 / 0 / 0 |

This continuation adds **27 tests**: 22 common tests and 5 iOS file-reader tests. The single common report test covers eight complete-PDF fingerprints. Earlier uncommitted tests remain enabled. No assertion, fixture, cancellation check or failure was disabled to get a passing result.

Lint passed with **0 errors and the same 25 warnings**: 3 `AndroidGradlePluginVersion`, 1 `GradleDependency`, 18 `NewerVersionAvailable` and 3 `TrustAllX509TrustManager` findings in the existing Bouncy Castle dependency. Existing compiler/deprecation warnings remain. These findings were not suppressed. No standalone ktlint/detekt task is configured.

Additional executed commands:

```sh
python3 scripts/check-kmp-packages.py
python3 scripts/check-kmp-ui.py
python3 scripts/sync-design-colors.py --check
python3 -m unittest discover -s scripts/tests -p 'test_*.py'
npm run check:reference
node --test tests/*.test.mjs
git diff --check
```

All passed: **545** first-party package/source-set/module checks, UI fixture/golden inventory integrity, design colour synchronization, **53 Python tests**, archived TypeScript engine integrity and **85 Node tests**. Optional canvas/DOMMatrix/Path2D warnings remain in the Node reader tests. New Kotlin/Markdown file whitespace and final diffs were checked separately from tracked-file `git diff --check`.

No live-account/backend test, physical-device session test, full Android UI/screenshot matrix, benchmark, signing, release package or store verification is claimed. Shared native tests verify real PDFKit/Vision paths; the Android selection verifies PDF policy and offline guest import/duplicate/OCR behavior. No runtime performance improvement is claimed from static cleanup. Final review confirmed no backend, website, dependency, target, persisted schema or public contract changes. Everything remains uncommitted.
