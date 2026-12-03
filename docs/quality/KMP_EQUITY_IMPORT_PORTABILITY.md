# Equity import KMP portability review

This report records a pre-commit verification checkpoint. Refer to Git history for the subsequent commit state.

Reviewed 3 December 2026. Scope: the equity rules, their shared document helpers and the common local-engine cancellation boundary. Earlier uncommitted formatting, decomposition, constants and typed intermediates are retained.

## Actual targets and dependencies

`core` configures JVM, Android, `iosArm64` and `iosSimulatorArm64`. There is no configured JS/Wasm target. The reviewed common code uses Kotlin standard-library math/text, kotlinx serialization/datetime and common coroutines. No Java, Android, Foundation or JavaScript API is required by these rules. Native PDF acquisition/extraction remains in the existing platform source sets; no new expect/actual layer is justified for standard-library operations.

## Rounding: clarified without changing policy

`DocumentParsing.kt` formerly called its common `floor(number + .5)` helper `jsRound`. That was a historical name, not a call into JavaScript. It is now `roundUsingHalfOffset`; both callers in bond parsing/projection and `cents` use the renamed helper. Its formula is unchanged.

Do not replace it with `kotlin.math.round`: that function uses ties-to-even. The existing half-offset addition also has signed-zero, large-Double and binary rounding edge behavior; the new common tests freeze those outcomes. Parser/projection `cents` is intentionally kept separate from the existing `roundedMoney` policy. This pass does not redefine money precision or rounding rules. [Kotlin round documentation](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.math/round.html).

`documentNumber` retains its independent decimal-precision, scaled-Long and amount limits. The scaled-unit cap is checked alongside the converted Double's amount/finiteness limits; it does not make later Double arithmetic decimal-exact. Its six possible numeric token regexes are now compiled once with the same expressions and options.

## Number, date and locale assumptions

| Assumption | Evidence and disposition |
| --- | --- |
| Fixed broker, market and currency | The contract path recognizes BK Capital/RSE/RWF. It does not derive currency or financial terms from the device locale. This existing format scope and the two-company ticker mapping are unchanged. |
| Dot decimal and comma thousands grouping | `documentNumber` accepts source tokens such as `1,234.56`; it rejects decimal commas, spaces, signs and exponent notation. This is the supported document grammar, not the user's display locale. Existing acceptance/rejection and precision limits are preserved in tests. |
| English month names | `equityDatePattern` and `documentMonths` explicitly recognize English abbreviations/full names. Case-insensitive label/date matching is retained. A translated UI does not imply support for translated broker PDFs. |
| Canonical calendar dates | `validDocumentDate` admits exactly canonical four-digit `YYYY-MM-DD` representations using common `LocalDate`. Metadata date strings remain untrimmed; their canonical order permits the existing chronological string comparison. No time, UTC conversion or device time zone is involved. [LocalDate documentation](https://kotlinlang.org/api/kotlinx-datetime/kotlinx-datetime/kotlinx.datetime/-local-date/). |
| Different existing year windows | `isoDocumentDate` defaults to 2000–2199, while the equity path explicitly keeps `bounded = false`. Tests cover 1999 and 2200 so a cleanup cannot silently impose the other formats' bounds on contracts. |
| Invariant case conversion | Common `uppercase()`/`lowercase()` are used without platform locale APIs. They use invariant Unicode mappings, not the device's default locale. [Kotlin uppercase documentation](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.text/uppercase.html). |
| Regex engines are not identical | Common Regex syntax/options have platform differences; Native documentation also flags matching differences. Existing case-sensitive identifier patterns and case-insensitive document patterns are preserved. Tests cover the supported ASCII labels and English month aliases; they do not prove all Unicode whitespace/case-folding cases equivalent. No narrower ASCII-only normalization was silently introduced. [Kotlin Regex documentation](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.text/-regex/). |

## Cancellation and bounds

The equity validator has fixed field counts, and its parsing functions are synchronous pure rules. They do not own coroutine scopes. Adding platform thread interruption, a global coroutine context or callback plumbing to every pure getter would introduce unnecessary coupling.

The actual operation owner is `KotlinInvestmentEngine.run`: a common Mutex serializes operations; `Dispatchers.Default` owns CPU work; the current Job is cancelled by cancel/destroy; native extraction is followed by `ensureActive`. This pass adds checks after synchronous parsing and before converting an expected parse failure to a user-facing error. Cancelled work must not publish a parsed result or be reclassified as an ordinary unsupported-document error.

Existing Android/iOS extractors check cancellation between pages, the import pipeline checks after parser completion and before publishing data, and `InvestmentProjection` keeps its existing monthly-loop `currentCoroutineContext().ensureActive()` check. These checks and ownership are preserved.

Remaining limitation: a running native OCR operation or single Regex call is not forcibly interruptible by portable coroutine cancellation. The 150-second engine timeout is cooperative, not CPU preemption. The mobile acquisition boundary caps PDFs at 10 × 1024 × 1024 bytes (10 MiB; the UI calls this 10 MB), 10 pages, 5 OCR pages and 200,000 extracted characters; the pure synchronous parser API itself does not impose that adapter limit. This pass does not promise immediate mid-match cancellation. Further work would require measured problematic inputs and a bounded/chunked parser design, with separate compatibility tests. [Coroutine ensureActive documentation](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines/ensure-active.html), [withTimeout documentation](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines/with-timeout.html).

## Verification

- Before changing the rounding helper: `./gradlew :core:jvmTest --tests '*DocumentParsingPortabilityTest' --tests '*NativeEngineReferenceTest' --console=plain` passed against the existing implementation (3s).
- Eight new common characterization tests cover half-offset/cents boundaries, signed zero, large Double values, ISO/leap dates, the equity year window, English month aliases and fixed number grammar/precision/bounds. They use synthetic text only.
- After the change, the same focused command passed (3s).
- Final command, using the existing local JDK 21:

```sh
./gradlew :core:jvmTest :core:testAndroidHostTest :core:iosSimulatorArm64Test \
  :app:shared:testAndroidHostTest \
  :app:shared:compileKotlinIosArm64 :app:shared:compileKotlinIosSimulatorArm64 \
  --console=plain
```

This passed in **34 seconds**. Actual XML results:

| Task | Tests | Failures/errors/skips |
| --- | ---: | ---: |
| `:core:jvmTest` | 190 | 0 / 0 / 0 |
| `:core:testAndroidHostTest` | 188 | 0 / 0 / 0 |
| `:core:iosSimulatorArm64Test` | 187 | 0 / 0 / 0 |
| `:app:shared:testAndroidHostTest` | 633 | 0 / 0 / 0 |

The eight new portability tests executed successfully on all three core test targets. All 20 equity characterization tests also passed there. Native test compilation, linking and execution ran; this is not merely an iOS production compilation claim. The shared iOS device/simulator production compilations passed on Xcode 26.3. Existing compiler/deprecation warnings remain.

The shared test task includes the three existing engine cancellation/destruction/retry tests. No lifecycle assertion was weakened or test excluded. Engine cancellation was tested on the Android host; no shared-engine iOS runtime or physical-device cancellation run is claimed.

`python3 scripts/check-kmp-packages.py` passed for 530 source/test files. `git diff --check` passed. No standalone ktlint/detekt task is configured by this change.
- No JS/Wasm verification or physical-device checks are claimed; those targets/checks were not added. No complete Unicode regex parity or immediate cancellation guarantee is claimed.

Official references were accessed on 3 December 2026. No backend, website, financial formula, persisted schema or supported-company lookup was changed.
