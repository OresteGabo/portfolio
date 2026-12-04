# Closed-value type safety

Verification checkpoint: 3 December 2026; commit readiness re-confirmed 4 December 2026. KMP application only; no backend, website, dependency, signing or deployment changes in this phase. The preceding import fixes are preserved. Their baseline was saved under `/tmp/inzira-before-enums` before this pass; all other source comparisons use baseline commit `068b0ea`.

## Inspection and scope

Inspected the core/shared modules, common and native source sets, existing enum conventions, JSON compatibility models, persistence, rendering and routing consumers. Existing types such as `ImportState`, `ImportOutcome`, `InvestmentGoalPeriod`, `BondStatus` and `NotificationDestination` are retained rather than replaced mechanically.

The enum pass changes 84 Kotlin source/test files and introduces 20 enums at actual closed variation points:

| Responsibility | Types / adoption |
| --- | --- |
| PDF families and supported identities | Core `InvestmentDocumentKind`, `SupportedCurrency`, `RseEquity`; parser dispatch/emission, internal parsed equity identity, RWF-specific rules, shared reviews and receipts. |
| Financial lifecycle and cash activity | Core `InvestmentStatus`, `ShareOrderStatus`, `CashLedgerKind`; ledger admission/calculation, projections, reports, calendars, guest validation/storage, share history and duplicate recovery. |
| Statement reconciliation | `StatementItemState`, `StatementReconciliationStatus`, `StatementDecisionAction`; immutable evidence interpretation, UI actions/counts and API writes. These are separate fields with different vocabularies. |
| Notifications and native delivery | Shared `NotificationKind`, `SubscriptionStage`; inbox, routing, Android push/reminders/progress/presentation and widget form events. Swift wire maps remain unchanged. |
| Navigation and preferences | `AppDestination`, `DocumentSection`, `NotificationPanel`, `UiThemeMode`, `PortfolioChartStyle`; typed local state with explicit stable String Savers and existing String callback adapters. |
| Contract correction review | `ShareContractField`, `ShareContractValueKind`; one ordered set of compared wire fields, numeric/date/text policy and exhaustive UI labels/formatting. Currency/BK checks use typed core members. |
| Screen-local choices | `BondPaymentPeriod`, `InvestmentToolSection`; typed payment/tool selection with legacy saved labels. |

`InvestmentStatus.CANCELLED` represents existing legacy reads; guest write admission still allows only its original four bond/two share states. The dashboard's `BondStatus.ALL` remains a UI filter. Cash-ledger kinds, PDF kinds, notification kinds and statement-row kinds are not conflated merely because each field is called `kind`.

## Boundary and behavior rules

- External JSON/FCM/storage values remain strings with their existing spelling and order. New serialization uses explicit wire/saved properties, not enum member names. Existing persisted `ImportState`/`ImportOutcome` names remain unchanged compatibility contracts.
- Lookup functions return null for missing/unknown values and perform no automatic case folding or trimming. Existing callers retain their prior normalization where it was already present.
- Unknown external records retain prior inclusion/exclusion and generic rendering behavior. No failed enum lookups are compared to each other as proof of matching identity.
- RSE lookup is the existing ten-company catalogue plus the exact legacy BK alias. Equal nonblank open ISINs still compare normally; the alias branch explicitly requires known BK identity. Printed company names remain source data.
- Actual financial formulas, arithmetic grouping, rounding, validation precedence and write payload shapes are unchanged. Existing golden/reference tests remain authoritative.
- Valid legacy route/panel/preference/selector keys restore through String Savers. Unsupported private UI saved values now return null from restoration and reset to the screen initializer (Home, Upcoming or Cash flows as applicable); old untyped private selectors could enter their alternate branch for corrupt/unknown strings. This is limited to invalid UI restoration, not financial/API data. Current writers emit only the known keys.
- Source references, bond ISINs, record IDs, notes, URLs, translated labels, native Intent/MIME/PDF identifiers, arbitrary grouped currency data and server-driven Library categories remain open data. Enums do not validate PDF authenticity or make external business data correct by themselves.

The existing unknown cash-activity display fallback still says “Share sale”; enum decoding returns null and write admission rejects the unknown kind. A wording correction is separate from this behavior-preserving pass. Guest migration result labels and some settings/search metadata remain raw boundary/presentation strings; no speculative universal state hierarchy is introduced.

The [coding standard](../architecture/KMP_CODING_STANDARD.md) now records the enum/wire/unknown-state conventions.

## Verification

JDK 21: `/Users/muhirwagabooreste/Library/Java/JavaVirtualMachines/ms-21.0.9/Contents/Home`.

Initial host gate:

```sh
JAVA_HOME=/Users/muhirwagabooreste/Library/Java/JavaVirtualMachines/ms-21.0.9/Contents/Home \
./gradlew :core:jvmTest :app:shared:testAndroidHostTest :app:androidApp:assembleDebugAndroidTest --console=plain
```

Passed, 34 seconds. Log: `/tmp/inzira-enums-host.log`.

Full KMP/native/export gate:

```sh
JAVA_HOME=/Users/muhirwagabooreste/Library/Java/JavaVirtualMachines/ms-21.0.9/Contents/Home \
./gradlew :core:jvmTest :core:testAndroidHostTest :core:iosSimulatorArm64Test \
  :app:shared:testAndroidHostTest :app:shared:iosSimulatorArm64Test \
  :app:shared:compileKotlinIosArm64 :app:shared:compileKotlinIosSimulatorArm64 \
  :app:shared:linkDebugFrameworkIosArm64 :app:shared:linkDebugFrameworkIosSimulatorArm64 \
  :app:androidApp:assembleDebugAndroidTest :app:androidApp:lintDebug \
  -PiosTestDevice=CCCB8E2A-46A3-4F87-A9D2-BB6A1937BA2C --console=plain
```

Passed, 2m47s; 194 tasks. Log: `/tmp/inzira-enums-kmp.log`.

| Suite | Tests | Failures / errors / skips |
| --- | ---: | ---: |
| Core JVM | 256 | 0 / 0 / 0 |
| Core Android host | 254 | 0 / 0 / 0 |
| Core iOS simulator | 253 | 0 / 0 / 0 |
| Shared Android host | 719 | 0 / 0 / 0 |
| Shared iOS simulator | 753 | 0 / 0 / 0 |

Total: 2,235 test executions. Both iOS frameworks link and both iOS production targets compile. Existing financial/PDF/reference fixtures were not regenerated. Lint passes with zero errors and the same 25 existing warnings; compiler warnings and framework bundle-ID inference warnings remain. No build configuration was changed to suppress them.

Independent read-only reviews found no financial or wire-contract defect and explicitly reviewed nullable lookups, normalization, allowed-state subsets, legacy aliases, immutable evidence interpretation and saved route values. They identified the private invalid-selector recovery difference documented above.

Final static commands passed:

```sh
python3 scripts/format-kmp.py --check
python3 scripts/check-kmp-packages.py
python3 scripts/check-kmp-ui.py
python3 scripts/sync-design-colors.py --check
git diff --check
```

579 Kotlin/build sources pass guarded formatting; 580 source/test paths pass package/module ownership checks. UI inventory/golden hashes and generated colour integrity pass. Inventory validation alone is not device or screenshot execution.

The initial permission review for simulator boot timed out before execution; the allowed retry booted successfully. A concurrent agent formatter briefly used a different local JDK output; a single final JDK21 formatter run passed its literal/tree guards. Neither event changed application behavior or disabled checks.

Android device gate (isolated emulator; no concurrent CLI UI inspection or native compilation):

```sh
ANDROID_SERIAL=emulator-5554 JAVA_HOME=/Users/muhirwagabooreste/Library/Java/JavaVirtualMachines/ms-21.0.9/Contents/Home \
./gradlew :app:androidApp:connectedDebugAndroidTest \
  -Pandroid.injected.device.serial=emulator-5554 \
  -Pandroid.testInstrumentationRunnerArguments.class=dev.orestegabo.portfolio.investments.NavigationUsabilityTest,dev.orestegabo.portfolio.investments.SettingsNavigationUiTest,dev.orestegabo.portfolio.investments.CashLedgerUiTest,dev.orestegabo.portfolio.investments.ImportConversationUiTest,dev.orestegabo.portfolio.investments.CompanySharePdfNativeTest,dev.orestegabo.portfolio.investments.ShareContractReviewUiTest,dev.orestegabo.portfolio.investments.PendingShareImportUiTest,dev.orestegabo.portfolio.investments.ExistingSharePurchaseLinkUiTest,dev.orestegabo.portfolio.investments.NotificationTargetEditorTest,dev.orestegabo.portfolio.investments.MarkAllNotificationsReadUiTest,dev.orestegabo.portfolio.investments.PriceNotificationDateUiTest,dev.orestegabo.portfolio.BondReminderNotificationTest#stageDecodingPreservesReminderProgressAndUnknownStageFallback \
  --console=plain
```

**Passed: 14 tests, zero failures/errors/skips, 3m41s.** Explicitly targeted disposable `Sequo_References_API_36_1` / `emulator-5554`, with Wi-Fi/data disabled. Coverage includes navigation/back/draft/retry/duplicate-submit, nested Settings/theme/large-text/keyboard flows, sale ledger behavior, chat import, native all-ten-company extraction, contract correction and pending-link choices/recovery/privacy, notification dates/bulk read/target editor and stage decoding/progress/unknown-stage fallback. Log: `/tmp/inzira-enums-device.log`.

New common regressions cover exact known/unknown/case/whitespace decoding, wire roundtrips, all RSE companies/legacy BK, ledger variants and validation order, read-only cancellation/write subsets, open/unknown identity safety, statement evidence/action policy and saved route/preference keys. The new Android reminder test verifies actual native presentation mapping. No screenshot reference was regenerated; selected UI tests cover their existing theme/large-text variants, not every screen/device combination.

Final diff review and static checks pass. This enum phase modifies no backend files. Commit readiness on 4 December re-confirmed all KMP tasks with unchanged cached inputs (10s; `/tmp/inzira-commit-kmp-check.log`), guarded formatting (579 sources), package ownership (580 paths), UI inventory and design-colour integrity. Previously executed unit/native/UI results remain the evidence for unchanged application sources. The disposable simulators were shut down after verification.

No real account, production credentials or user financial PDFs are used as new fixtures. No physical-device, remote notification delivery or iOS visual verification is claimed.
