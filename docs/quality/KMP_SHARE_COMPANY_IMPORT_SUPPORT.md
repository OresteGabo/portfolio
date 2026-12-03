# Share purchase company import support

This report records a pre-commit verification checkpoint. Refer to Git history for the subsequent commit state.

Updated 3 December 2026. This is the company-catalogue feature update following the
[readability/refactoring checkpoint](KMP_END_TO_END_REFACTOR_REVIEW.md). Its intentional recognition
changes supersede the earlier two-company mapping limitation in the equity portability/edge-case reports.
Those reports retain their historical results rather than being rewritten as current verification.

## Supported scope

Both Android and iPhone use the same `core/commonMain` purchase-contract parser. It recognizes the
following identifiers in the existing **BK Capital equity purchase contract, RSE exchange, RWF currency**
layout. This adds company recognition; it does not claim support for every broker, sale contract, arbitrary
PDF layout or unreadable scan. File/page limits, review-before-save and financial reconciliation remain in force.

| Company | App ticker | Canonical ISIN |
| --- | --- | --- |
| BK Group | BOK | RW000A1JCYA5 |
| Bralirwa | BLR | RW000A1H63N6 |
| I&M Bank Rwanda | IMR | RW000A2DN989 |
| Cimerwa | CMR | RW000A2QAPH5 |
| KCB Group | KCB | KE0000000315 |
| Nation Media Group | NMG | KE0000000380 |
| Uchumi Supermarkets | USL | KE0000000489 |
| Equity Group | EQTY | KE0000000554 |
| RH Bophelo | RHB | ZAE000244737 |
| MTN Rwandacell | MTNR | RW000A3CNNB4 |

The RSE's [19 July 2024 market report, equity table](https://rse.rw/IMG/pdf/rwanda_stock_exchange_market_report_for_friday_19th_july_2024_.pdf#page=2)
publishes these pairs. The [CMA 2016/2017 report, Table 2](https://www.cma.rw/fileadmin/user_upload/CMA_Annual_Report_2016-2017.pdf#page=17)
also confirms the full BK code and identifies `RW000A14UYP4` as Crystal Telecom (`CTL`), not the MTN
code. The [RSE market page](https://www.rse.rw/equities-market) confirms the ten current app symbols.
Sources checked 3 December 2026. Archived RSE PDF URLs are indexed but some direct downloads redirect
to the exchange's newer site; no paid data subscription was used.

## Implementation and compatibility

- `EquityDocumentRules.kt` uses one private, read-only `rseTickersByIsin` lookup outside the parsing function.
  The local file already contained the ten corrected canonical pairs when this implementation began;
  they were retained. No inferred security-name match, arbitrary ISIN truncation or new platform table is added.
- The exact legacy BK input `RW000A1JCYA` is retained alongside the canonical code. Previously supported
  documents/fixtures continue to work. Accepted source ISINs and printed company names remain unchanged
  in the reviewed/saved fields; the alias does not rewrite records or PDFs.
  Existing uppercase normalization still applies to lowercase ISIN text; the shortened alias is not
  expanded into a different stored identifier.
- Unknown/malformed identifiers and the former Crystal Telecom code still produce a missing ticker and
  cannot pass local purchase validation. A company-like printed name does not override an unknown ISIN.
- The previous characterization that expected canonical BK to remain unsupported is intentionally replaced
  by positive canonical-company coverage, while keeping legacy BK and unknown-code rejection assertions.
- Existing fee arithmetic, amounts, dates, validation tolerances, backend payload shape, uploads, duplicate
  resolution and pending confirmation behavior are unchanged. This is an identifier-support change.

An independent read-only review found no other company whitelist in client validation, guest normalization,
company grouping, quote matching, pending matching or purchase retries. The market watchlist already contains
all ten tickers. The companion Spring checkout's purchase/order/market validation and initial database ticker
constraint accept generic ticker strings. No backend source, schema, deployment or live account was changed.
This is source compatibility evidence, not a claim that the deployed backend revision was queried.

NMG/USL/RHB may use the existing generic/ticker artwork. Dedicated logos are optional presentation work and
are not required for importing their purchases.

## Regression protection

- `EquityCompanyPurchaseTest`: all ten companies through document dispatch/review/validation, exact source
  identity, lowercase identifiers, canonical and legacy BK, unknown/former/malformed codes, unchanged
  financial rejection, and no new admission of sales, another broker or another currency.
- `EquityDocumentEdgeCasesTest`: existing BK/I&M behavior and unknown identifier rejection remain protected.
- `CompanyShareImportIntegrationTest`: actual shared engine/review/validated save input for all ten companies;
  pending matching selects only the same company. Ten purchases deliberately share references, dates and
  amounts; the recording client API retains ten distinct holdings and retries add no writes or PDF acquisition.
  This isolates client matching/dispatch; it does not assert that the real backend permits identical broker
  references across companies or verify server/database idempotency.
- `CompanySharePdfNativeTest` (Android) and `IosCompanySharePdfNativeTest` (iOS) each generate ten vector
  PDFs and run actual native extraction, the shared parser and validated import input. Assertions cover
  company identity, source ISIN/name, dates, quantity, price, fees and net cost without OCR. Existing native
  tests retain scan/OCR and PDF-security coverage. No user or friend's PDF is modified or copied into tests.

## Verification

JDK 21: `JAVA_HOME=/Users/muhirwagabooreste/Library/Java/JavaVirtualMachines/ms-21.0.9/Contents/Home`.
Evidence logs use the local `/tmp/inzira-company-support-*` prefix.

### Baseline before production edits

`./gradlew :core:jvmTest --tests '*EquityCompanyPurchaseTest' --console=plain` — **expected failure,
6 tests / 1 failure, 15s**. All canonical-company tests passed against the already-corrected local map;
the new legacy-compatibility test demonstrated that removing the shortened BK key broke existing input.
Log: `red.log`. The compatibility defect was fixed; this failed baseline is not reported as a successful gate.

`./gradlew :app:shared:testAndroidHostTest --tests '*CompanyShareImportIntegrationTest' --console=plain`
— **2 tests passed, 11s**, using synthetic transport and extracted text. Log: `app-baseline.log`.

### Focused after the fix

```sh
./gradlew :core:jvmTest --tests '*EquityCompanyPurchaseTest' --tests '*EquityDocument*Test' \
  --tests '*DocumentParsingPortabilityTest' \
  :app:shared:testAndroidHostTest --tests '*CompanyShareImportIntegrationTest' \
  --tests '*ImportedPurchaseCommitTest' --tests '*PendingShareImportMatchTest' \
  --tests '*ImportDuplicatesTest' --tests '*DocumentParserAdapterTest' --console=plain
```

**Passed, 84 tests (47 core + 37 shared), 6s.** Log: `focused.log`.

### Full KMP and compilation verification

```sh
./gradlew :core:jvmTest :core:testAndroidHostTest :core:iosSimulatorArm64Test \
  :app:shared:testAndroidHostTest :app:shared:iosSimulatorArm64Test \
  :app:shared:compileKotlinIosArm64 :app:shared:compileKotlinIosSimulatorArm64 \
  :app:androidApp:assembleDebugAndroidTest :app:androidApp:lintDebug \
  -PiosTestDevice=CCCB8E2A-46A3-4F87-A9D2-BB6A1937BA2C --console=plain
```

**Passed, 2m55s**, 192 actionable tasks (43 executed / 149 up-to-date). Log: `kmp.log`.
Both iOS production targets compile; native/shared suites ran with the booted simulator's OS services.

| Suite | Tests | Failures / errors / skips |
| --- | ---: | ---: |
| Core JVM | 237 | 0 / 0 / 0 |
| Core Android host | 235 | 0 / 0 / 0 |
| Core iOS simulator | 234 | 0 / 0 / 0 |
| Shared Android host | 680 | 0 / 0 / 0 |
| Shared iOS simulator | 714 | 0 / 0 / 0 |

The iOS total includes the new native all-company PDF test. Financial/reference, old legacy BK/native
fixtures, import retries, pending linking and guest/storage tests pass without regenerating golden data.
Lint passes with 0 errors and the same 25 existing warnings: 3 AGP version notices, 1 dependency notice,
18 newer-version notices and 3 Bouncy Castle `TrustAllX509TrustManager` findings. Existing compiler
warnings remain. No tool/dependency versions or production financial rules were changed.

### Static checks

```sh
python3 scripts/format-kmp.py --check
python3 scripts/check-kmp-packages.py
python3 scripts/check-kmp-ui.py
python3 scripts/sync-design-colors.py --check
git diff --check
```

All passed: formatter 558 files / 0 requiring layout, package/module/common-platform checks 559 source/test
files, existing UI/golden inventory and design-colour integrity. Formatter log: `format.log`.
The UI inventory check verifies references/hashes, not execution of every UI journey.

### Android native/device verification

The target is the verified disposable AVD `Sequo_References_API_36_1` / `emulator-5554`; no physical
phone or live account is used. Wi-Fi/data were disabled for the native tests:

```sh
ANDROID_SERIAL=emulator-5554 ./gradlew :app:androidApp:connectedDebugAndroidTest \
  -Pandroid.injected.device.serial=emulator-5554 \
  -Pandroid.testInstrumentationRunnerArguments.class=dev.orestegabo.portfolio.investments.CompanySharePdfNativeTest,dev.orestegabo.portfolio.investments.NativePdfPolicyTest,dev.orestegabo.portfolio.investments.GuestPdfNativeTest \
  --console=plain
```

**Passed, 5 tests / 0 failures or skips, 38s.** Log: `android-native.log`; XML retained at
`/tmp/inzira-company-support-android-native-results`. This includes the new all-ten-company actual
PDF extraction test, existing document-policy/security tests, signed/wrapped-field fixtures and an
offline guest select/review/save/duplicate/scan-OCR flow. Connectivity was then restored.

```sh
ANDROID_SERIAL=emulator-5554 ./gradlew :app:androidApp:connectedDebugAndroidTest \
  -Pandroid.injected.device.serial=emulator-5554 \
  -Pandroid.testInstrumentationRunnerArguments.class=dev.orestegabo.portfolio.investments.ImportConversationUiTest \
  --console=plain
```

**Passed, 1 test / 0 failures or skips, 1m2s.** The existing conversation review, error/retry, save,
library and purchase-link journey still works. Log: `android-chat.log`; XML retained at
`/tmp/inzira-company-support-android-chat-results`. Both Android runs use the configured Test
Orchestrator. Neither assertions nor lifecycle scenarios were disabled. The disposable emulator
and iOS test simulator were shut down after verification.

### Limits

No real-account upload, deployed-backend/API/database test, physical-phone test, new broker layout,
arbitrary scan compatibility, full UI/screenshot matrix, Xcode host/extension build, release/signing
build or remote CI run is claimed. Native PDFBox/PDFKit extraction on the tested synthetic layouts
and the configured shared/core targets are verified as described; this does not authenticate documents.

No commit or push was requested. Existing unrelated uncommitted refactoring work is preserved.
