# KMP project refactoring review

This report records a pre-commit verification checkpoint. Refer to Git history for the subsequent commit state.

This initial pass is followed by [the deeper workflow waves](KMP_REFACTORING_WAVES.md), which supersede its projection/parser/report/guest-backup follow-up recommendations. Its verification results below describe the earlier point in time.

Reviewed 3 December 2026. Scope: the complete mobile KMP repository, including source-set/build inventory, shared domain/network code, application state, Compose conventions and native Android/iOS adapters. The optional Ktor starter and Swift host/extensions were inspected for boundaries; no server, website, API, database or deployment changes were made.

## Inspection and chosen strategy

The dependency direction is already sensible: Android/iOS hosts use `:app:shared`, which uses `:core`. The optional `:server` starter also consumes core but is not a mobile dependency. `core` contains financial rules and a separate `network` package; it is not exclusively a domain module. The app uses constructor/factory injection, Compose observable state and `PortfolioModel`/feature collaborators, rather than a DI framework or a universal reducer.

Configured Kotlin 2.4.21 / Compose Multiplatform 1.12.2 / Material 3 1.12.0-alpha03 versions were read from the version catalogue and retained. The configured targets are Android and iOS device/simulator in shared, plus JVM in core. `jvmShared` supplies the common JVM/Android decimal and HTTP implementations. Native ports appropriately own PDFKit/Vision or PDFBox/ML Kit, secure storage, biometrics, file access and capture protection. The app's settings/secure-storage ports and local guest repository remain its persistence boundaries; no database framework was introduced.

The initial inventory covered all handwritten Kotlin/Swift source and test sets, excluding build/cache output:

| Area | Source/test files at inspection | Source-set observations |
| --- | ---: | --- |
| `core` | 82 | 36 common production files, common tests, Android/JVM tests, JVM-shared and iOS actuals |
| `app/shared` | 449 | Common Compose/workflows/tests; 19 Android and 23 iOS production files; native iOS tests |
| `app/androidApp` | 75 | Android entry points, delivery/widgets/intents and extensive instrumentation tests |
| `app/iosApp` | 17 | Swift host, sharing, widgets and Live Activity extensions |

All modules/source sets were inventoried. Detailed behavioral review concentrated on the risk-bearing workflows selected below; this does not claim a line-by-line audit of every icon, translation or screen.

The important pain points were compressed multi-operation functions, ambiguous string/Pairs used internally, and duplicated native policies. Line count alone was misleading: `FrenchStrings.kt` is 2,125 lines of translation data, whereas a 78-line ledger file combined validation, sale allocation and cash aggregation. `PortfolioModel` and `InvestmentApp` remain substantial orchestration owners, with existing collaborators and tests that should be respected.

The chosen sequence was to characterize observable contracts, make cohesive local extractions, preserve existing dependency direction, then verify every affected locally supported target. No module fragmentation, new dependency/interface framework, broad package rename or UI redesign was justified.

## Changes in this pass

### Financial ledger

[InvestmentLedger.kt](../../core/src/commonMain/kotlin/dev/orestegabo/portfolio/investments/InvestmentLedger.kt) now separates common transaction admission, purchase selection, typed sale terms, sale allocation and per-currency cash summaries. `ShareSaleTerms` and `RecordedCashSources` are private intermediate values; public JSON and `RecordedCash` contracts remain unchanged. The numeric limits and currency pattern are named and reused.

Important preserved details:

- First-error precedence, exception categories, public parameter names and JSON insertion order.
- Only prior sales for the selected purchase consume its quantity/cost; dividends do not apply sale-specific quantity/status rules.
- Partial-sale proportional rounding, final-sale remainder consumption, monetary calculation grouping and reporting-date inclusivity.
- The balance read model's existing missing-cost zero fallback stays separate from a sale's missing-cost rejection. Review caught this distinction before final verification; a dedicated test now protects it.
- Only due manually confirmed coupon receipts enter recorded cash; scheduled/automatic coupons do not become cash receipts.

No financial formula, rate, rounding policy, precision representation or validation threshold was changed.

### Networking and session representation

[PortfolioApi.kt](../../core/src/commonMain/kotlin/dev/orestegabo/portfolio/network/PortfolioApi.kt) retains HTTP orchestration and delegates its cohesive cookie-jar/snapshot responsibility to internal [SessionCookies.kt](../../core/src/commonMain/kotlin/dev/orestegabo/portfolio/network/SessionCookies.kt). A private `SavedCookie` replaces positional `Pair<Cookie, Long?>`. Private path-admission and bounded-response helpers make request flow readable, with explicit imports and named limits.

Snapshot schema/order, session-name allowlist, origin checks, expiry/clock semantics, validation-before-clear behavior, per-cookie locking, redirects, response limits, channel cleanup, timeout/cancellation/error mapping and performance metric ordering are retained. The public quote transport has a different response policy and was deliberately not forced through this helper. Restore was not redesigned into a new atomic transaction.

### Shared account loading and startup state

[AccountSnapshotReader.kt](../../app/shared/src/commonMain/kotlin/dev/orestegabo/portfolio/investments/AccountSnapshotReader.kt) now describes a short sequence: compact capability probe, investment rows, pending-bond source, documents, monthly contribution totals, snapshot assembly. A private `SnapshotInvestments` names bond/share lists. Individual helpers expose optional-resource and compatibility decisions without additional service layers.

The tri-state capability cache, legacy concurrent request/await order, overview-first duplicate priority, old-response contribution fallback, cancellation/401 behavior and optional-failure handling remain unchanged. Deferred documents are deliberately re-read at assembly because a parallel fetch may have updated them.

[PortfolioModel.kt](../../app/shared/src/commonMain/kotlin/dev/orestegabo/portfolio/investments/PortfolioModel.kt) keeps lifecycle/session ownership. Startup failure routing uses a private `StartupSyncSection` enum instead of hidden `"portfolio"` / `"documents"` string control values. A suspending private handler retains the original session-clear/lock sequence and generation guards. Optional resource failures still do not masquerade as portfolio or document failures.

### Native PDF portability

Android and iOS extractors now use common [PdfOcrPolicy.kt](../../app/shared/src/commonMain/kotlin/dev/orestegabo/portfolio/investments/PdfOcrPolicy.kt) for the existing sparse-text threshold and raster-scale formula: 80 non-whitespace characters, maximum 3× scale, 8 million pixels and 4096-pixel edges.

Platform dimension validation, Android integer sizing, iOS floating-point renderer sizing, acquisition, security checks, dispatchers, cancellation and renderer/OCR resource ownership remain in their native implementations. Preview rendering intentionally retains its different resolution budget. This is shared pure policy, not a reason to abstract native APIs behind another interface.

### Existing pending work

Earlier uncommitted equity-import formatting, constants, decomposition, typed intermediates, portability/cancellation tests and the separately reviewed RWF-token bug fix were preserved. See [the portability review](KMP_EQUITY_IMPORT_PORTABILITY.md) and [edge-case review](KMP_EQUITY_IMPORT_EDGE_CASES.md). They are not represented as newly discovered changes in this pass.

## Size, visibility and dependencies

| Owner | Before → after lines | Responsibility result |
| --- | --- | --- |
| `InvestmentLedger.kt` | 78 → 205 | Short admission flow, named sale/cost/cash operations; compressed statements expanded |
| `PortfolioApi.kt` | 161 → 201 | HTTP orchestration/path/body policy; cookie responsibility removed; statements expanded |
| `SessionCookies.kt` | New, 118 | One internal session cookie/snapshot owner; private typed saved values |
| `AccountSnapshotReader.kt` | 65 → 140 | Readable request/fallback sequence, private operations and typed row pair |
| `PortfolioModel.kt` | 1,146 → 1,176 | Existing coordinator retained; typed startup failure destinations |
| `PdfOcrPolicy.kt` | New, 24 | One platform-independent OCR admission/resolution policy |

Physical lines increased where compressed code was expanded. The objective was fewer independent concerns per operation and explicit contracts, not an arbitrary size target. New implementation helpers/types remain private or internal. Module graph, platform targets, dependencies, storage keys, serialized fields, external API paths and public signatures are unchanged.

## Regression protection

This pass adds **26 tests** to existing common test infrastructure:

- `LedgerValidationContractTest`: 8 cases for shape/order, immutability, validation precedence, duplicate purchase selection, distinct dividend rules, date boundaries, final cost remainder, missing cost and empty/per-currency cash.
- `SessionSnapshotBoundaryTest`: 4 cases for allowlist/schema, same-key replacement/path distinctions, malformed/oversized restore retention and expired-row validation order.
- `AccountSnapshotCompatibilityTest`: 6 cases for invalid metadata/cache reset, transient failure retry, duplicate priority and supplied totals, old compact fallback, 401 and cancellation identity.
- `SecureSessionTest`: 2 startup failure-routing cases.
- `PdfOcrPolicyTest`: 6 boundary/golden cases for sparse text, whitespace and independent raster budgets/orientation.

The first seven ledger tests, cookie tests, initial OCR helper tests and snapshot/session tests passed before their respective production changes. The eighth ledger case was added during review to protect the distinct missing-cost defaults. Existing financial, import, persistence, session and frozen-reference tests remain intact; no expected fixture was regenerated or assertion weakened.

## Verification

All Gradle commands used the existing JDK 21 through `JAVA_HOME=/Users/muhirwagabooreste/Library/Java/JavaVirtualMachines/ms-21.0.9/Contents/Home`. Logs in `/tmp` are local evidence, not durable CI artifacts.

Before production changes:

```sh
./gradlew :core:jvmTest --tests '*LedgerValidationContractTest' \
  --tests '*LedgerRegressionTest' --tests '*InvestmentLedgerTest' \
  --tests '*SessionSnapshotBoundaryTest' \
  :app:shared:testAndroidHostTest --tests '*PdfOcrPolicyTest' --console=plain

./gradlew :app:shared:testAndroidHostTest \
  --tests '*AccountSnapshotCompatibilityTest' --tests '*AccountSnapshotReaderTest' \
  --console=plain
```

Passed in 16s and 1s respectively. The two added `SecureSessionTest` startup cases then passed against the original startup code during a 15s focused post-snapshot verification run; ledger/network financial/reference and snapshot/OCR suites passed in that same run. See `/tmp/inzira-project-refactor-baseline.log`, `/tmp/inzira-project-snapshot-baseline.log` and `/tmp/inzira-project-focused-refactor.log`.

Final full regression, compilation and lint command:

```sh
./gradlew :core:jvmTest :core:testAndroidHostTest :core:iosSimulatorArm64Test \
  :app:shared:testAndroidHostTest \
  :app:shared:compileKotlinIosArm64 :app:shared:compileKotlinIosSimulatorArm64 \
  :app:androidApp:assembleDebugAndroidTest :app:androidApp:lintDebug --console=plain
```

The first attempt caught a new extraction error: the startup failure handler was missing `suspend`, although `clearSession` suspends. Compilation failed on the shared Android and both iOS targets. The handler was corrected to retain its original suspending context; nothing was suppressed or excluded. The identical final command **passed in 1m 54s**, 176 actionable tasks (31 executed, 1 from cache, 144 up-to-date). Logs: `/tmp/inzira-project-full-verification.log` and `/tmp/inzira-project-full-verification-final.log`.

Native verification used the existing disposable Android reference emulator with Wi-Fi/data disabled for local-only PDF tests and an iPhone 17 Pro Max simulator on iOS 26.2:

```sh
ANDROID_SERIAL=emulator-5554 ./gradlew \
  :app:shared:iosSimulatorArm64Test :app:androidApp:connectedDebugAndroidTest \
  -PiosTestDevice=CCCB8E2A-46A3-4F87-A9D2-BB6A1937BA2C \
  -Pandroid.injected.device.serial=emulator-5554 \
  -Pandroid.testInstrumentationRunnerArguments.class=dev.orestegabo.portfolio.investments.NativePdfPolicyTest,dev.orestegabo.portfolio.investments.GuestPdfNativeTest \
  --console=plain
```

**Passed in 1m 3s**, including actual shared native test compilation/linking/execution and all four selected Android instrumentation tests. Log: `/tmp/inzira-project-native-verification.log`. Final XML results:

| Suite | Tests | Failures / errors / skips |
| --- | ---: | ---: |
| Core JVM | 215 | 0 / 0 / 0 |
| Core Android host | 213 | 0 / 0 / 0 |
| Core iOS simulator | 212 | 0 / 0 / 0 |
| Shared Android host | 647 | 0 / 0 / 0 |
| Shared iOS simulator, including native PDF/OCR | 675 | 0 / 0 / 0 |
| Selected Android native PDF/OCR instrumentation | 4 | 0 / 0 / 0 |

Android lint passed with **0 errors and 25 warnings**: 3 `AndroidGradlePluginVersion`, 1 `GradleDependency`, 18 `NewerVersionAvailable` and 3 `TrustAllX509TrustManager` findings in the existing Bouncy Castle dependency. These were neither suppressed nor resolved by this refactor. Existing Kotlin compiler/deprecation warnings also remain.

Additional executed checks:

```sh
python3 scripts/check-kmp-packages.py
python3 scripts/check-kmp-ui.py
python3 scripts/sync-design-colors.py --check
python3 -m unittest discover -s scripts/tests -p 'test_*.py'
npm run check:reference
node --test tests/*.test.mjs
git diff --check
```

All passed: 537 first-party package/source-set/module checks, UI fixture inventory/golden integrity, design-colour synchronization, **53 Python tests**, archived TypeScript reference integrity and **85 Node tests**. Node reported optional canvas/DOMMatrix/Path2D polyfill warnings; it did not fail. No standalone ktlint/detekt task is configured.

No physical-phone, live-account/backend, full Android UI/screenshot matrix, benchmark, release signing or store-delivery verification is claimed. The Android instrumentation selection tests native PDF behavior; it is not a claim that every Android UI test was executed. No fixture, test assertion or dependency requirement was relaxed. Final source/diff checks found no backend, website, target, dependency or persisted/public contract changes. Everything remains uncommitted.

## Remaining work and intentional limits

- `PortfolioModel` (1,176 lines) still coordinates many account/session/feature operations. Future cohesive extraction should retain the heavily tested security and lifecycle owner rather than move state wholesale into a generic manager.
- `InvestmentApp` (567 lines) still has intertwined route flags and compressed navigation cleanup. A later navigation-focused pass needs restoration, form-draft and external-entry tests; no route rewrite was mixed into this change.
- `InvestmentProjection` and other document formats still contain compact arithmetic/parsing workflows. Preserve frozen output, cancellation checks and documented rounding conventions when handling those separately.
- Platform secure storage/biometrics/capture implementations remain intentionally different. Similar iOS bounded stream loops need tests for their different empty-file/error timing before consolidation.
- Incomplete equity identifier mapping, prefix captures and contradictory PDF notices remain the explicitly documented import ambiguities from the previous review. No speculative alias or grammar policy was introduced.
- Declarative translations, generated legal content and icon path data were not split or mechanically rewritten. No runtime performance, full Unicode regex parity, accessibility certification or visual-regression improvement is claimed.

For new work, continue the [package/module guide](../architecture/PACKAGE_GUIDE.md): pure business policies stay in core; account state/workflows stay with shared owners; native resources stay in leaf source sets. Test meaningful outcomes before altering financial or import rules, preserve wire/storage compatibility, and execute applicable common/native checks before committing.
