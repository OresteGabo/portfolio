# RWF imports and share contract reconciliation

Verification checkpoint: 3 December 2026; commit readiness re-confirmed 4 December 2026. At the local verification checkpoint the corrected-contract backend endpoint had not been deployed. Backend main pushes run the existing test/candidate-health-check/production-promotion workflow; consult its run for current deployment status.

## Requested behavior

- Share imports accept RWF only. An RWF declaration cannot override another printed currency. ISIN identifies the company; printed issuer names are preserved without being used as an identity cross-check.
- Complete broker references survive extraction, including hyphens, slashes and alphanumeric report IDs. Unknown trailing text is no longer silently discarded from numeric/ISIN fields.
- A corrected contract updates an explicitly selected purchase instead of creating another holding. The user reviews old/new document terms first.
- A pending share request can be suggested when execution happens later, including a different month/year, or at a different price. Selection remains explicit.

## Ownership and safeguards

`core/EquityDocumentRules.kt` owns supported contract labels, complete-field admission, RWF/RSE declarations and charge-row grammar. Quantities, percentage columns and RWF/FRW amount labels remain supported; foreign currencies cannot be discarded before reading a row's final amount. `StatementDocumentRules.kt` also rejects contradictory balance/declaration currencies and lower-case foreign-code notices. BNR FRW/RWF grammar and existing financial formulas/tolerances are unchanged.

`ShareContractReconciliation.kt` compares all imported document terms, including settlement dates, individual charges and full references. Personal notes, server metadata and computed valuations are not PDF corrections. Company candidates use ISIN, with only the documented historic BK alias (`RW000A1JCYA` / `RW000A1JCYA5`) treated as equivalent. Source identifiers are not silently rewritten.

`ShareContractConversationReview.kt` requires an explicit pending/existing/separate-purchase choice whenever candidates exist. Existing broker contract/report identity prevents presenting a misleading new-purchase choice. Changes are displayed with the existing hidden-number semantics. The reviewed source snapshot is frozen rather than following background refreshes.

`PortfolioImports` retains file selection, digest reuse, receipts, progress and retries. The same bytes reuse the saved PDF. A revised file can be stored as new evidence while the previous file remains in Library. A failed generic pending confirmation keeps all review choices available; choosing another action clears the previous attempt's order selection.

`ImportedPurchaseWriter` checks the full saved document terms and does not treat a changed trade date as a new contract identity. Explicit corrections use the additive backend endpoint `PUT /api/bonds/equities/{id}` with `{confirmed, expected, purchase}`. The companion backend implementation:

- locks the account and owned holding;
- validates all replacement amounts/dates and owned share-contract evidence;
- rejects stale source snapshots and duplicate financial/contract/report identities;
- keeps the holding ID, creation time, notes, status and executed-order links;
- retains old PDF files;
- rejects changes to holdings with linked cash-ledger transactions;
- treats an already completed identical update as an idempotent retry.

No schema migration or existing API replacement is required. Local verification did not deploy a service or mutate a real account. Backend files live in the companion `gabo-portfolio-api` checkout and have their own integration tests/API guide.

## Pending order limits and open decision

Automatic suggestions require the same company/currency/full quantity and a request date no later than execution. Exact-price/same-month candidates rank first without being selected automatically. Explicitly linking an already imported purchase retains its existing date flexibility.

**Partial execution remains guarded pending the user's choice:** whether unexecuted shares remain pending or the PDF closes the whole request. The current backend confirms a full quantity only; relaxing the client quantity check would incorrectly close the remainder. No partial-fill accounting policy has been invented.

Supported brokers/layouts, fixed English PDF dates and number grammar, file/page/OCR limits, statement-wide balance reconciliation and document authenticity are separate from these changes. Recognition still does not authenticate a signer.

## Verification

JDK: `/Users/muhirwagabooreste/Library/Java/JavaVirtualMachines/ms-21.0.9/Contents/Home`.

Backend in the real checkout, using the fenced disposable local PostgreSQL database:

```sh
JAVA_HOME=/Users/muhirwagabooreste/Library/Java/JavaVirtualMachines/ms-21.0.9/Contents/Home STRUCT_TEST_LOCAL_POSTGRES=true \
STRUCT_TEST_DATABASE_URL=jdbc:postgresql://127.0.0.1:56438/struct_test_share_corrections \
GABO_DATABASE_URL=jdbc:postgresql://127.0.0.1:56438/struct_test_share_corrections \
GABO_DATABASE_USER=struct_test GABO_DATABASE_PASSWORD= \
./gradlew test bootJar --console=plain
```

Passed: 149 tests, zero failures/errors/skips, 39 seconds. Eleven new backend integration tests cover corrections, identity/evidence preservation, ownership, stale snapshots, lost responses, parallel changes, collisions, ledger restrictions and both BK alias directions. Log: `/tmp/inzira-contract-backend-checkout.log`.

Consolidated KMP verification:

```sh
JAVA_HOME=/Users/muhirwagabooreste/Library/Java/JavaVirtualMachines/ms-21.0.9/Contents/Home ./gradlew :core:jvmTest :core:testAndroidHostTest :core:iosSimulatorArm64Test \
  :app:shared:testAndroidHostTest :app:shared:iosSimulatorArm64Test \
  :app:shared:compileKotlinIosArm64 :app:shared:compileKotlinIosSimulatorArm64 \
  :app:androidApp:assembleDebugAndroidTest :app:androidApp:lintDebug \
  -PiosTestDevice=CCCB8E2A-46A3-4F87-A9D2-BB6A1937BA2C --console=plain
```

Passed, 2m32s: core JVM 247, core Android host 245, core iOS 244, shared Android host 695, shared iOS 729; all zero failures/errors/skips (2,160 test executions). Both iOS production targets compile. This run precedes the final equivalent BK-set allocation extraction and ID-bound alignment; the final combined device run below verifies those sources too. Log: `/tmp/inzira-import-improvements-kmp-final.log`.

Earlier intermediate failures are retained as evidence: four intended red parser cases before implementation; one overlapping-agent Gradle output collision; and two translation catalogue assertions after adding new UI phrases. The final catalogue appends 24 reviewed translations and independently preserves all 2,112 historical source/value pairs in their existing order. Its reviewed count/fingerprint is updated; historical ordering assertions remain intact.

### Android device/native verification

```sh
ANDROID_SERIAL=emulator-5554 JAVA_HOME=/Users/muhirwagabooreste/Library/Java/JavaVirtualMachines/ms-21.0.9/Contents/Home \
./gradlew :app:androidApp:connectedDebugAndroidTest \
  -Pandroid.injected.device.serial=emulator-5554 \
  -Pandroid.testInstrumentationRunnerArguments.class=dev.orestegabo.portfolio.investments.ShareContractReviewUiTest,dev.orestegabo.portfolio.investments.PendingShareImportUiTest,dev.orestegabo.portfolio.investments.ExistingSharePurchaseLinkUiTest,dev.orestegabo.portfolio.investments.CompanySharePdfNativeTest,dev.orestegabo.portfolio.investments.NativePdfPolicyTest \
  --console=plain
```

Passed: nine tests, zero failures/errors/skips, 1m41s. This includes three new review/retry/privacy journeys, existing pending/imported-purchase linking, all-ten-company real Android PDF extraction and native PDF safety cases. Synthetic fixtures only, offline disposable `Sequo_References_API_36_1`; light/dark and 1.6x text review variants execute. Log: `/tmp/inzira-import-improvements-device-isolated.log`.

An earlier combined compiler/device run failed: System UI ANR covered the app (events report `com.android.systemui` keyguard service ANR before tests; screenshot `/tmp/inzira-import-active.png`). A CLI layout inspection also competed with instrumentation and was not repeated. The failed run/results are retained under `/tmp/inzira-import-improvements-device.log` and `failed-device-results`. After compilation finished, the emulator was cold-restarted, its unobstructed Home Screen was visually checked, and all nine tests reran separately. No app test assertion, privacy control or failure was disabled.

A final common-only refinement makes case-only source reference changes reviewable instead of silently ignoring them; its new shared regression and final KMP gates pass as recorded below. The nine UI/native tests precede that comparison-only refinement; screen structure and parser source are unchanged.

### Static checks

```sh
python3 scripts/format-kmp.py --check
python3 scripts/check-kmp-packages.py
python3 scripts/check-kmp-ui.py
python3 scripts/sync-design-colors.py --check
git diff --check
```

Passed: 563 formatted sources, 564 source/test package ownership paths, UI/golden inventory and design-colour integrity. Lint has zero errors and the same 25 existing warnings; existing compiler warnings remain. The UI inventory check is not device execution or a pixel comparison. No golden references were regenerated.

No physical Honor, Samsung or iPhone session, live import, or live backend correction is claimed. The task's PostgreSQL cluster and Android emulator were stopped after testing; logs and synthetic test outputs remain available.

### Final source verification

After the exact-reference refinement, reran the consolidated command above without `:app:androidApp:assembleDebugAndroidTest` (the unchanged device harness had already built/run). **Passed, 1m59s**, 152 tasks. Core JVM 247, core Android host 245, core iOS 244, shared Android host 696, shared iOS 730: **2,162 executions, zero failures/errors/skips**. Both iOS production compilations and Android lint pass. Log: `/tmp/inzira-import-improvements-last-gates.log`.

Final app/backend diff whitespace checks pass. Commit readiness on 4 December re-confirmed the KMP gate (10s, cached unchanged inputs) and backend test/build gate (4s, cached unchanged inputs); logs are `/tmp/inzira-commit-kmp-check.log` and `/tmp/inzira-commit-backend-check.log`. Earlier executed tests remain the evidence for the unchanged sources. The partial-fill remainder policy remains a separate open decision. The disposable simulators were shut down after verification.
