# KMP consistency and standardization review

This report records a pre-commit verification checkpoint. Refer to Git history for the subsequent commit state.

Reviewed 3 December 2026. This continues the [workflow refactorings](KMP_REFACTORING_WAVES.md) and preserves their pending work. The objective here was a repeatable, repository-wide handwritten Kotlin standard plus focused cleanup of the remaining session/navigation seams. It was not a new architecture or financial policy change.

## Repository scan and coverage

The scan covered KMP modules, package ownership, every Kotlin source/test set, Gradle scripts, platform boundaries, recurring compressed statements/import styles, large orchestrators, error/localization contracts and existing verification tools.

The final formatter scope contains **546** files:

| Module | Source sets / files |
| --- | --- |
| Core | commonMain 37; commonTest 41; Android main/host test 1 each; JVM main/shared 1 each; JVM tests 4; iOS main 2 |
| Shared app | commonMain 198; commonTest 124; Android main 19 / host tests 3; iOS main 24 / tests 10 |
| Android host | main 10; debug 2; instrumentation tests 63 |
| KMP Gradle | Root build/settings and the three mobile module scripts: 5 |

The initial mechanical batch checked 545 files and reformatted 526. The additional known-drift regression file was added afterward and formatted separately. All final files pass the same check. Handwritten French translations are included; generator-owned `*.generated.kt`, vendored/generated Material icon paths, Swift host files, build output and the optional server are excluded from this Kotlin formatter. Their existing integrity/compilation checks remain enabled.

The module graph remains Android host → shared → core, with existing constructor/factory injection and native ports. No dependency, Kotlin/Compose version, application ID, storage schema, API route or public signature was changed. KMP Gradle scripts received layout changes only. The Spring backend and website were not modified.

## Cohesive standard and enforcement

The maintained [KMP coding standard](../architecture/KMP_CODING_STANDARD.md) is linked from `app/AGENTS.md` and complements the [package guide](../architecture/PACKAGE_GUIDE.md). It establishes:

- Four-space indentation, a 120-column layout target, UTF-8/LF, consistent branches/continuations/builders, and independent operations on separate lines.
- Explicit cross-module/domain imports, retained aliases and documented cohesive DSL/test/native namespace exceptions.
- Meaningful stage functions and private/internal typed intermediates, rather than file-length caps or generic utility dumps.
- Domain-specific names and explicit condition/policy types, while treating public parameter names, wire fields, storage keys and route identities as compatibility contracts.
- Core business rules in commonMain, native resources in platform source sets, and intentional distinctions between ISO dates, Kigali market dates and device-local timestamps.
- Comments explaining unusual ordering, ownership, rounding, fallback and recovery rules; no mechanical narration of obvious code.
- Characterization and native/UI gates appropriate to changed behavior, with no silent fixture or assertion relaxation.

The development-only formatter is **ktfmt 0.65**, pinned to the official artifact and SHA-256 digest. Its Kotlin language style is configured for four-space blocks/continuations and 120 columns. Official release/source references: [release](https://github.com/Kotlin/ktfmt/releases/tag/v0.65), [formatter usage](https://github.com/Kotlin/ktfmt/blob/v0.65/README.md), [toolchain catalogue](https://github.com/Kotlin/ktfmt/blob/v0.65/gradle/libs.versions.toml), accessed 3 December 2026. The formatter's embedded parser uses Kotlin 2.4.10; compatibility with this project's Kotlin 2.4.21 was verified on the actual source and configured targets, rather than assumed.

`scripts/format-kmp.py` downloads only the public pinned artifact, caches it under ignored `.gradle/kmp-format`, verifies its digest and runs locally. It is not an app runtime dependency or packaged asset. The existing CI job now invokes its self-check and formatting check; no new paid service or runner was added.

### Guarding the mechanical pass

The Java runner stages every proposed file before writing any file. It retains complete original string/template expressions, including raw JSON, regexes, shaders, translations and test fixtures. It then compares parsed Kotlin tree structure and import sets/aliases, allowing layout/comments/optional separators and import order changes. Expression/statement ownership is retained, so removing a separator cannot silently attach a lambda to another call.

The guard is conservative, not a proof of all application behavior. Unsupported syntax or a changed parsed structure fails the batch instead of skipping a file. Synthetic self-checks reject changed operators, parameter/property kinds, aliases, literal values and call/lambda ownership; they also check raw-literal preservation, idempotence and no partial writes after a later parse failure. The first large trial exposed KDoc handling in the guard, which was corrected to recognize PSI comments before the successful all-file write. No file was written by that rejected trial.

Unused imports are not automatically removed. Native resolution, overloaded extensions and aliases still require target compilation. A separate pre-format source snapshot was retained in `/tmp/inzira-before-standard-format.zip` for review; it is local evidence, not a committed artifact.

## Focused changes beyond formatting

### Remembered-session orchestration

`PortfolioModel.resumeRememberedAccount` now narrates the existing sequence and delegates cached read-model publication, verification-failure policy and account/session binding to private helpers. It reuses `SavedAccountPortfolio` and `VerifiedRememberedAccount`; generation, foreground and guest guards stay at the original orchestration boundaries. The eight-second verification timeout is named.

Private `allowLocked` control flags became `AccountActionPolicy.ORDINARY` / `SESSION_CONTROL`. The name makes the existing dual permission visible: session-control work bypasses lock and saved-offline-read-only admission, while guest/busy guards always apply. All seven existing control/recovery calls retain their prior admission; the ordinary public action is unchanged. The distinct 401 cleanup paths were not merged.

Two new common tests cover the complete cached first frame before server verification and failure to persist a legacy account binding. Existing session/model tests and independent source review protect suspension/mutation order, credential rotation and authorization cleanup.

### Navigation intentions

`InvestmentApp` has named local notification-opening and imported-purchase handlers, with the original callbacks forwarding to them. Record resolution remains inside `model.action`, so account/history reads occur at action time. The existing purchase-ID regex is cached with identical pattern/options and full-match semantics.

State declarations, effect/remember keys, route/reset priority, renderer conditions, callback-time reads and existing null assertions were retained. No visual redesign or navigation framework was introduced.

### Translation catalogue

Five duplicate declarations were removed. Two had conflicting text (`Updated`, `Unrealized gain / loss`); three repeated the same value (`Subscriptions closed`, `Tenor (years)`, `Unlock with {0}`). The cleanup preserves **first key position and last runtime value**, matching the old map behavior. It does not choose new translations.

Two common tests protect all **2,112 ordered entries**, the five winning values/positions and template selection. Their fixed ordered-catalogue digest remains `6676c7006bf2150ad543d406b13d91985dfe5bd61daf44e445f34cf6aa28656c`. Expectations were not re-recorded after cleanup.

### Tooling and maintained checks

Seven network-free Python tests exercise all mobile source-set selection/exclusions, artifact integrity, validated cache reuse, interrupted/bad downloads and rejection of unsupported paths before execution. Python 3.9 compatibility was checked on this laptop. The formatter's Java checks exercise actual parser/literal/staged-write protection. These checks complement the existing package/module/common-platform rules rather than replacing them.

## Subtle edge cases and potential bugs retained for review

| Priority | Evidence | Finding and disposition |
| --- | --- | --- |
| High | `ProtectedAccountPortfolio.kt`: `AccountPortfolioCache.read`; new `KnownBehaviorDriftTest` | A malformed/future-dated **optional** cached quote board rejects the entire otherwise-readable offline snapshot. Clock correction can expose this. The new synthetic test demonstrates current rejection and recovery; whether only quotes should be discarded needs a separate recovery-policy decision. |
| Medium | `KotlinInvestmentEngine.kt`, `UserFacingErrors.kt`, `FrenchStrings.kt`; new `KnownBehaviorDriftTest` | The newer authored PDF error mentions application forms, while the approved error/translation catalogue retains the older bond-result wording. Exact allowlist lookup therefore returns the safe generic fallback. A test exercises the real engine/error boundary. Centralizing or approving/localizing the message would intentionally change displayed behavior and is not included here. |
| Medium | `InvestmentApp.kt`: toolbar callbacks using `model.documentPreview!!` | Availability is checked during composition but some callbacks reread preview state later. Teardown can theoretically invalidate it before invocation. Capturing a previous snapshot or changing null recovery is a timing-policy change; the potential race is documented, not claimed reproduced or silently fixed. |
| Medium | `InvestmentApp.kt`: detail backdrop eligibility | English screen-title strings select detail backdrop behavior. A label change can affect rendering policy. Typed destination identity requires a dedicated route/capture regression pass; current labels and behavior are preserved. |
| Review | `PortfolioGuestWorkspace.kt`: `write` | State publication checks foreground/generation/mode, while completion callbacks do not use the same foreground gate. Whether background durable completion should notify/navigate needs an explicit lifecycle policy. No gate was tightened incidentally. |
| Clarified | `PortfolioModel.kt`: `runAction` | The formerly named lock-only Boolean also controlled saved-read-only bypass. The new private policy type documents the actual capability; permissions are unchanged. |
| Resolved without behavior change | `FrenchStrings.kt` | Duplicate declarations hid conflicting source values. All runtime values and map/template priority remain identical after deduplication. |

Earlier catalogue/PDF grammar, simulator funding/date and backup compatibility/cancellation questions remain documented in [the workflow-wave review](KMP_REFACTORING_WAVES.md). Formatting did not resolve or worsen them by changing literal grammar, financial formulas or stored values. A characterization test describes current behavior, not permanent approval of that policy.

## Verification

All Gradle/formatter invocations used the existing JDK 21 through `JAVA_HOME=/Users/muhirwagabooreste/Library/Java/JavaVirtualMachines/ms-21.0.9/Contents/Home`. Evidence logs below are local `/tmp` files, not committed CI artifacts.

### Baseline and focused checks

Before session/catalogue cleanup:

```sh
./gradlew :app:shared:testAndroidHostTest --tests '*FrenchStringsContractTest' \
  --tests '*AppLanguageTest' \
  --tests '*SecureSessionTest.cachedFirstFrameRestoresItsCompleteReadModelBeforeServerVerification' \
  --tests '*SecureSessionTest.failedLegacyAccountBindingSaveDoesNotClaimOrPersistABoundPortfolio' \
  --console=plain
```

**Passed in 9s**: catalogue 2, language 7 and new session 2 cases. Log: `/tmp/inzira-standard-baseline.log`. The complete translation digest was fixed before removing the duplicate declarations.

After cleanup:

```sh
./gradlew :app:shared:testAndroidHostTest --tests '*FrenchStringsContractTest' \
  --tests '*AppLanguageTest' --tests '*SecureSessionTest' --tests '*PortfolioModelTest' \
  --tests '*GuestSessionTest' --tests '*NotificationRoutingTest' --console=plain
```

**Passed in 27s**, 101 tests, 0 failures/errors/skips. Log: `/tmp/inzira-standard-focused.log`. Separate source reviews compared both session and navigation changes to their saved formatted originals and found no actionable behavior differences.

### Formatter and static gates

```sh
python3 scripts/format-kmp.py --self-test
python3 scripts/format-kmp.py --write
python3 scripts/format-kmp.py --check
python3 scripts/check-kmp-packages.py
python3 scripts/check-kmp-ui.py
python3 scripts/sync-design-colors.py --check
python3 -m unittest discover -s scripts/tests -p 'test_*.py'
npm run check:reference
node --test tests/*.test.mjs
git diff --check
```

All passed. The first write was guarded over all 545 then-existing files; three intentional semantic-cleanup files and the new known-drift test were formatted afterward. Final check: **546 checked, 0 need formatting**, with literal/tree checks passing. Logs: `/tmp/inzira-format-all.log`, `/tmp/inzira-format-final-write.log`, `/tmp/inzira-standard-format-check.log`.

Package/common-platform/module checks passed for **547 first-party source/test files** (a different scope from the formatter's generated/server/build-script exclusions). UI fixture/golden inventory and design-colour synchronization passed. **60 Python tests** (including 7 new formatter-wrapper cases), **85 Node tests** and archived TypeScript engine integrity passed. Logs: `/tmp/inzira-standard-python.log`, `/tmp/inzira-standard-node.log`, `/tmp/inzira-standard-reference.log`. The Java self-checks passed against the actual pinned formatter/parser. New source/document whitespace was checked in addition to tracked-file `git diff --check`.

### Full KMP compilation and regression suites

```sh
./gradlew :core:jvmTest :core:testAndroidHostTest :core:iosSimulatorArm64Test \
  :app:shared:testAndroidHostTest :app:shared:iosSimulatorArm64Test \
  :app:shared:compileKotlinIosArm64 :app:shared:compileKotlinIosSimulatorArm64 \
  :app:androidApp:assembleDebugAndroidTest :app:androidApp:lintDebug \
  -PiosTestDevice=CCCB8E2A-46A3-4F87-A9D2-BB6A1937BA2C --console=plain
```

**Passed in 3m 29s**, 192 actionable tasks (52 executed, 140 up-to-date). Log: `/tmp/inzira-standard-final-verification.log`. Both iOS production targets compiled; core/shared native test compilation, linking and execution ran. The fixed report/reference/catalogue expectations were not updated after cleanup.

| Suite | Tests | Failures / errors / skips |
| --- | ---: | ---: |
| Core JVM | 231 | 0 / 0 / 0 |
| Core Android host | 229 | 0 / 0 / 0 |
| Core iOS simulator | 228 | 0 / 0 / 0 |
| Shared Android host | 659 | 0 / 0 / 0 |
| Shared iOS simulator | 692 | 0 / 0 / 0 |

This pass adds six common tests: two catalogue, two remembered-session and two explicitly named known-drift characterizations. Those tests describe current outcomes; they do not silently fix the flagged behavior.

Lint passed with **0 errors and the same 25 warnings**: 3 `AndroidGradlePluginVersion`, 1 `GradleDependency`, 18 `NewerVersionAvailable` and 3 `TrustAllX509TrustManager` findings in the existing Bouncy Castle dependency. Existing Kotlin compiler/deprecation warnings remain. No warning suppression, toolchain upgrade or excluded test was introduced. There is no standalone detekt task.

### Android native and UI gates

The reference emulator name was explicitly verified as `Sequo_References_API_36_1` / `emulator-5554`. Native PDF tests ran with Wi-Fi/data disabled; connectivity was restored for the synthetic UI gates. Every request in the affected UI fixtures uses their existing synthetic/test transport.

```sh
ANDROID_SERIAL=emulator-5554 ./gradlew :app:androidApp:connectedDebugAndroidTest \
  -Pandroid.injected.device.serial=emulator-5554 \
  -Pandroid.testInstrumentationRunnerArguments.class=dev.orestegabo.portfolio.investments.NativePdfPolicyTest,dev.orestegabo.portfolio.investments.GuestPdfNativeTest \
  --console=plain

ANDROID_SERIAL=emulator-5554 ./gradlew :app:androidApp:connectedDebugAndroidTest \
  -Pandroid.injected.device.serial=emulator-5554 \
  -Pandroid.testInstrumentationRunnerArguments.class=dev.orestegabo.portfolio.investments.NavigationUsabilityTest,dev.orestegabo.portfolio.investments.NotificationTargetEditorTest,dev.orestegabo.portfolio.investments.ImportConversationUiTest,dev.orestegabo.portfolio.investments.SettingsNavigationUiTest \
  --console=plain
```

Both passed: **4 native PDF/OCR tests in 29s**, then **4 UI gates in 1m 56s**, each with 0 failures/errors/skips. Logs: `/tmp/inzira-standard-native-android.log`, `/tmp/inzira-standard-navigation-android.log`. The first run's XML was retained in `/tmp/inzira-standard-native-android-results` before the second run replaced the Gradle result directory. These tests cover offline native import/duplicates/OCR, navigation/retry, notification target save/cancel, conversation library/purchase links and nested settings/search/privacy editors.

### Final review and limits

The final diff was reviewed as a broad guarded mechanical pass plus the separately reviewed session/navigation/catalogue changes. Generated sources, dependency catalogues, backend and website remain unchanged. Literal/public/wire/storage contracts and numerical rules are preserved; intentional behavior questions are listed above rather than changed by convention.

No full Android UI/screenshot matrix, manual pixel review, physical-phone test, live-account/backend test, benchmark, release/signing/store-delivery run or remote GitHub CI execution is claimed. CI enforcement is configured but has not been pushed/run remotely. Formatting and source structure do not establish a measured performance gain. All work remains uncommitted.
