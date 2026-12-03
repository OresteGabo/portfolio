# KMP end-to-end refactoring review

This report records a pre-commit verification checkpoint. Refer to Git history for the subsequent commit state.

Reviewed 3 December 2026. This is the current index for the cumulative, uncommitted KMP cleanup,
including the [project review](KMP_PROJECT_REFACTOR_REVIEW.md),
[workflow waves](KMP_REFACTORING_WAVES.md) and
[repository standardization](KMP_STANDARDIZATION_REVIEW.md). Their recorded commands/results
belong to those earlier checkpoints; final verification for this checkpoint is recorded below.

## Inspection and chosen strategy

The inspection covered source/test sets and build configuration in `core`, `app/shared` and
`app/androidApp`, plus the existing Swift host/native integration boundaries. The application
uses Kotlin 2.4.21, Compose Multiplatform 1.12.2, existing Material 3 components, lifecycle
ViewModels, manual constructor/factory injection, Ktor, JSON compatibility models and existing
local/secure persistence adapters. No replacement architecture or injection framework was needed.

The module direction remains `androidApp → shared → core`. Core has JVM, Android and both iOS
ARM64 targets; the shared UI has Android and both iOS targets. Its existing `jvmShared` source
directory supplies the JVM/Android decimal implementation. Native PDF, filesystem, biometric,
notification and widget capabilities remain native. The optional Ktor server is not a mobile
dependency or the production Spring backend.

The expensive problems were compressed code, repeated string/field reads, multi-stage financial
and document workflows, hidden mutation/retry ordering, large orchestration/presentation owners
and insufficient characterization of boundary behavior. The strategy was to establish a guarded
mechanical standard, then isolate cohesive stages and test the actual contracts before moving
them. Public signatures, serialized/storage fields, permissions, formulas and UI identity are
preserved. The earlier narrow rejection of an invalid `RWFX` currency prefix is separately
identified in the equity edge-case report; it is not an incidental numeric-policy change here.

## Changes across the project

| Area | Refactoring and protection |
| --- | --- |
| Readability/layout | Pinned, literal/AST-guarded ktfmt pass over handwritten KMP Kotlin and relevant Gradle scripts; expanded compressed builders, branches, helpers and continuations. Generated/vendored code is excluded. The formatter and wrapper have their own regression tests. |
| Core financial rules | Private typed ledger/projection/insight stages, named limits/tolerances, explicit missing-cost behavior and documented calculation/order invariants. Formula/grouping/rounding expectations remain frozen. |
| Document interpretation | Cohesive identification, normalized field extraction and per-format intermediate values for existing bond/share/statement/application formats; cached regexes; synthetic malformed/boundary fixtures. Acquisition and persistence stay outside core parsers. |
| Transport/account snapshots | Internal cookie ownership and bounded response helpers; typed snapshot/startup outcomes and staged compatibility mapping. No endpoint or session-cookie contract changes. |
| Guest storage and reports | Archive admission/decoding separated from repository lock/durable replacement. Private report chapter writers retain exact PDF golden hashes. |
| Session/navigation | Named remembered-account stages/action policy and navigation intent handlers; existing generation/foreground/permission gates and callback-time reads preserved. |
| Native portability | Shared OCR budget policy; native renderer/security-scope/stream ownership retained. iOS bounded read helpers distinguish picker versus handoff empty-file admission. Android handoff stages now have direct synthetic contracts. |
| UI structure | Settings root owns drafts/navigation/dialog lifetime; cohesive page sections and stateless modal presentation extracted. Existing design tokens, list item order/keys, semantics, focus and callbacks retained. |
| Documentation/guardrails | Coding standard, package guide, scoped AGENTS rules, formatter CI checks and critical UI evidence inventory. No new runtime dependency, Gradle module, generated baseline or paid service. |

## Final responsibility extractions

Sizes below compare formatter-normalized sources immediately before and after the final extraction;
they do not compare compressed original code against formatted output. Total line reduction is not
the objective: declarations/imports increase when a useful responsibility becomes independently owned.

| Owner | Before → after | Responsibility/dependency change |
| --- | --- | --- |
| `PortfolioModel` | 2,037 → 2,011 lines | Keeps admission, session/action ownership, guest routing and observable state. Six signed-in investment write protocols delegate to the internal 74-line `PortfolioInvestmentWrites`, using the existing API and two model-owned reload/refresh callbacks. |
| `PortfolioImports` | 796 → 734 lines | Keeps selection, journal/receipts, bytes, upload progress, completion and refresh. Purchase-save entry point 119 → 51 lines; statement-save 64 → 50. Identical private personal-evidence upload is shared; public application/issuance protocols remain distinct. |
| `ImportedPurchaseWriter` | New, 102 lines | Owns lost-response duplicate lookup, consistency validation and confirm/reuse/create/update dispatch through `PortfolioDataApi`. Live API/evidence suppliers preserve reads across suspension. It does not own UI/session state. |
| `SettingsScreen` | 909 → 389 lines | Fourteen declarative sections move to `SettingsPageSections` (500 lines) and six stateless modals to `SettingsDialogs` (257 lines). No independent draft or navigation state is introduced. |
| Android `IncomingPdfIntent` | Previously one acquisition coroutine | URI selection, bounded/cooperatively cancellable reading and safe error mapping become internal host-local stages. Activity action/deep-link guards, IO dispatch, `use` closure, name query timing and inbox delivery remain with the Activity. |

No interfaces were added solely for these extractions. Existing feature package ownership remains
intact, and the scoped package/module/common-platform checks remain enabled.

## Tests and ordering contracts added at this checkpoint

- Seven account facade characterizations: create/update/delete, manual-confirm admission/body,
  pending-order reload timing, optional share ID behavior and failed callback/write/refresh ordering.
- Four direct investment-write contracts: live API ownership, write cancellation, reload cancellation
  and propagation of refresh failure without repeating the completed write.
- Eight import-commit characterizations: lost responses, conflict/ambiguous matches, selected pending
  order precedence/version, explicit/nested/blank ID priority, missing evidence ID, statement metadata
  and completed receipt/byte disposal before refresh failure.
- One synthetic settings device journey: exact secure-sign-in draft survives theme recomposition,
  successful completion and cancellation clear it, and cancelling logout preserves the account without
  submitting logout. Registered in the existing critical UI inventory.
- Six Android intent/stream contracts: stream-before-ClipData priority, URI admission, exact multi-chunk
  bytes/empty behavior/closure ownership, inclusive 10 MB limit, provider error/cancellation identity and
  the narrow safe-message allowlist. These are native helper tests, separate from the shared UI inventory.

Characterizations ran against the existing implementation before extraction. Direct collaborator tests
then supplement the facade tests; they do not replace end-to-end model/UI checks. Fixtures use synthetic
accounts, MockEngine/local test HTTP and synthetic byte streams, never user financial files or production
credentials. Independent source reviews compared each final extraction to a saved pre-extraction snapshot.

## Remaining risks and human decisions

These are preserved behaviors or scoped limitations, not claims that the codebase is now debt-free:

- `PortfolioModel` remains a broad lifecycle/session facade. Its 2,011 lines still justify future
  characterization-led session/goal/refresh extractions; simply moving the rest into another giant owner
  would not help. `InvestmentApp` remains a large route/renderer composition root.
- `FrenchStrings` is a large declarative catalogue, not a God Class. Earlier deduplication retains all
  2,112 ordered runtime entries and the frozen catalogue digest. Report drawing code is also primarily
  declarative and protected by exact PDF expectations.
- Account `saveEquity(holding, id, ...)` currently ignores the optional ID, while guest edits use it.
  The new test preserves this. Choosing account update behavior requires a separate API/product decision.
- Purchase retry semantics intentionally retain blank nested ID precedence, the existing bond reuse
  `contractDocumentId` condition, exact field comparisons, and the different admission of a fresh share
  import versus an evidence-reuse retry with no contract note. They were not silently “corrected.”
- Optional cached quote corruption currently invalidates the usable offline snapshot; the newer authored
  PDF error does not match the older exact error/translation allowlist. Existing known-drift tests and
  prior reports describe these recovery/message decisions.
- Earlier PDF catalogue/grammar, broker/security aliases, numeric/date/funding conventions, backup
  compatibility and post-commit cancellation decisions remain in the linked reports. Adding formats or
  changing financial rules needs explicit fixtures and policy approval, not more permissive generic parsing.
- Settings extraction preserves existing dynamic model reads, rather than inventing copied state. UI
  tests establish only the listed journeys; they do not prove every dialog/screen/OS configuration.
- Bounded native reading checks cancellation between reads. It cannot interrupt a provider blocked inside
  a synchronous read. This existing platform limitation was not hidden behind a new coroutine framework.

## Verification

All Gradle/formatter invocations use the existing JDK 21 through
`JAVA_HOME=/Users/muhirwagabooreste/Library/Java/JavaVirtualMachines/ms-21.0.9/Contents/Home`.
Logs under `/tmp/inzira-boundaries-*` are local evidence, not uploaded artifacts.

### Pre-extraction baselines

1. Account: `./gradlew :app:shared:testAndroidHostTest --tests '*AccountRecordWorkflowsTest' --tests '*PortfolioModelTest' --tests '*PendingPurchasesTest' --tests '*ImportConversationModelTest' --console=plain` — **passed, 8s** (`model-baseline.log`).
2. Imports: same task with `ImportedPurchaseCommitTest`, `ImportDuplicatesTest`, `PendingShareImportMatchTest`, `ApplicationFormImportSaveTest`, `PdfChunkUploaderTest`, `ImportConversationModelTest`, `DocumentUploadTest` selectors — **passed, 40s** (`import-baseline.log`).
3. Disposable Android AVD `Sequo_References_API_36_1`, API 36.1: `:app:androidApp:connectedDebugAndroidTest`, selecting `SettingsDialogLifecycleTest`, `SettingsNavigationUiTest`, `SettingsTargetEditorTest`, `InvestmentGoalPeriodUiTest` and `dev.orestegabo.portfolio.IncomingPdfContractTest` — **10 tests passed, 2m43s** (`ui-baseline.log`). An initially incorrect PDF-sharing package selector was ignored by the runner; it is not counted as coverage.
4. The correctly qualified `dev.orestegabo.portfolio.investments.PdfSharingTest` then ran separately — **1 test passed, 36s** (`pdf-baseline.log`). It covers cold/warm Activity delivery, recreation/delivery identity, exact bytes, rejection of external non-content URLs, read-only export grants and share completion.

### Post-extraction verification

#### KMP compilation and regression suites

```sh
./gradlew :core:jvmTest :core:testAndroidHostTest :core:iosSimulatorArm64Test \
  :app:shared:testAndroidHostTest :app:shared:iosSimulatorArm64Test \
  :app:shared:compileKotlinIosArm64 :app:shared:compileKotlinIosSimulatorArm64 \
  :app:androidApp:assembleDebugAndroidTest :app:androidApp:lintDebug \
  -PiosTestDevice=CCCB8E2A-46A3-4F87-A9D2-BB6A1937BA2C --console=plain
```

**Passed, 2m49s**, 192 actionable tasks (36 executed, 156 up-to-date).
Log: `/tmp/inzira-boundaries-final-kmp.log`. Both iOS production compilations and the changed
shared Android/iOS suites ran. Unchanged core task inputs were up-to-date; their retained reports
are included below rather than claimed as fresh executions.

| Suite | Tests in accepted reports | Failures / errors / skips |
| --- | ---: | ---: |
| Core JVM | 231 | 0 / 0 / 0 |
| Core Android host | 229 | 0 / 0 / 0 |
| Core iOS simulator | 228 | 0 / 0 / 0 |
| Shared Android host | 678 | 0 / 0 / 0 |
| Shared iOS simulator | 711 | 0 / 0 / 0 |

The 19 added common test methods pass on both configured shared test targets. Existing financial,
duplicate-import, pending-link, persistence, offline/session, cancellation and report/catalogue
contract tests pass. No golden expectation was regenerated. Lint passes with **0 errors and the
same 25 warnings**: 3 Android Gradle version notices, 1 dependency notice, 18 newer-version notices
and 3 existing Bouncy Castle `TrustAllX509TrustManager` findings. Existing Kotlin compiler warnings
also remain; no suppression/disabled test or dependency upgrade was used to obtain this result.

#### Android device checks

The AVD name was verified explicitly before mutation; only `emulator-5554` was targeted. With
Wi-Fi/data disabled, the existing `NativePdfPolicyTest` and `GuestPdfNativeTest` classes ran via:

```sh
ANDROID_SERIAL=emulator-5554 ./gradlew :app:androidApp:connectedDebugAndroidTest \
  -Pandroid.injected.device.serial=emulator-5554 \
  -Pandroid.testInstrumentationRunnerArguments.class=dev.orestegabo.portfolio.investments.NativePdfPolicyTest,dev.orestegabo.portfolio.investments.GuestPdfNativeTest \
  --console=plain
```

**4 native PDF/OCR tests passed, 34s**, no failures/skips. Log:
`/tmp/inzira-boundaries-native-android.log`; XML retained at
`/tmp/inzira-boundaries-native-android-results`. Connectivity was then restored.

The first final 14-test settings/navigation/import/handoff run was **interrupted, not passed**
after 13 completed tests (3m17s). The QEMU process disappeared during `ImportConversationUiTest`;
AGP recorded `device offline` and “expected 14 tests, received 13.” The host crash diagnostic
`qemu-system-aarch64-headless-2026-12-03-101220.ips` identifies `EXC_BAD_ACCESS`/SIGSEGV in
`CrashReporter::GenerateDumpAndDie` called by the emulator hang detector; its log records hung
QEMU main/CPU threads. This was an emulator-process failure, not an observed assertion mismatch.
The failed run remains in `/tmp/inzira-boundaries-final-android.log` and
`/tmp/inzira-boundaries-final-android-interrupted-results`, with its emulator log at
`/tmp/inzira-boundaries-emulator-hang.log`. The complete unchanged selection is rerun only after
a cold restart of the same AVD. No test, lifecycle scenario, assertion or renderer protection is removed.

After the verified cold restart, the complete unchanged selection **passed: 14 tests, 0 failures,
errors or skips, 3m51s**. Log: `/tmp/inzira-boundaries-final-android-recovered.log`; XML retained at
`/tmp/inzira-boundaries-final-android-recovered-results`. Exact invocation (with JDK 21 as above):

```sh
ANDROID_SERIAL=emulator-5554 ./gradlew :app:androidApp:connectedDebugAndroidTest \
  -Pandroid.injected.device.serial=emulator-5554 \
  -Pandroid.testInstrumentationRunnerArguments.class=dev.orestegabo.portfolio.investments.SettingsDialogLifecycleTest,dev.orestegabo.portfolio.investments.SettingsNavigationUiTest,dev.orestegabo.portfolio.investments.SettingsTargetEditorTest,dev.orestegabo.portfolio.investments.InvestmentGoalPeriodUiTest,dev.orestegabo.portfolio.IncomingPdfContractTest,dev.orestegabo.portfolio.investments.PdfSharingTest,dev.orestegabo.portfolio.investments.NavigationUsabilityTest,dev.orestegabo.portfolio.investments.NotificationTargetEditorTest,dev.orestegabo.portfolio.investments.ImportConversationUiTest \
  --console=plain
```

This verifies the new settings dialog lifecycle and six handoff contracts, existing nested settings/
search/privacy/goal editors in both themes/large text, actual cold/warm PDF intent/provider delivery,
draft preservation/retry/duplicate-submit prevention, notification-target save/cancel and the complete
conversation retry/save/library/purchase flow. The interrupted run is retained alongside the passing
run; it was not reclassified or hidden. Both test selections used the existing Android Test Orchestrator.

#### Formatting and static/support checks

```sh
python3 scripts/format-kmp.py --check
python3 scripts/format-kmp.py --self-test
python3 scripts/check-kmp-packages.py
python3 scripts/check-kmp-ui.py
python3 scripts/sync-design-colors.py --check
python3 -m unittest discover -s scripts/tests -p 'test_*.py'
npm run check:reference
node --test tests/*.test.mjs
git diff --check
```

All passed: **554 formatter files**, 0 needing layout changes; literal/tree guard self-tests;
**555** first-party package/source-test files with module/common-platform checks; UI inventory and
existing golden integrity; design resource integrity; **60 Python tests**, **85 Node tests** and
archived TypeScript reference integrity. Logs: `/tmp/inzira-boundaries-format.log`,
`format-self.log`, `python.log`, `node.log` and `reference.log` under the same prefix.
The UI inventory check validates references/hashes, not execution of every inventoried journey.

#### Scope and remaining verification limits

No full Android screenshot/device matrix, physical phone, manual pixel review, Swift/Xcode host or
extension build, release/signing build, remote CI run, backend/live-account test or performance
benchmark was executed in this checkpoint. The configured core/shared iOS targets and their native
tests were verified; that is not a claim that every Swift host integration was manually tested.
No standalone detekt task is configured. No runtime performance gain is claimed from decomposition.
The iOS test simulator was shut down after its passing tests; the disposable Android emulator is
stopped after the final gate. Review the listed policy ambiguities separately before changing behavior.

No backend/website/deployment, dependency version, signing configuration, financial formula, API
contract or golden expectation was changed by this checkpoint. Work remains uncommitted for review.
