# Equity import edge-case review

This report records a pre-commit verification checkpoint. Refer to Git history for the subsequent commit state.

Reviewed 3 December 2026. Scope: `EquityDocumentRules.kt`, shared document parsing helpers and KMP `commonTest` coverage. The earlier uncommitted refactors remain intact. All new examples are synthetic; no customer PDF or account was changed.

## Findings and disposition

Implementation references: [equity parsing and validation](../../core/src/commonMain/kotlin/dev/orestegabo/portfolio/investments/EquityDocumentRules.kt), [capture/date/number helpers](../../core/src/commonMain/kotlin/dev/orestegabo/portfolio/investments/DocumentParsing.kt), and [new common edge-case tests](../../core/src/commonTest/kotlin/dev/orestegabo/portfolio/investments/EquityDocumentEdgeCasesTest.kt).

### High: a currency prefix was accepted as RWF

`currencyNoticePattern` matched the substring `All figures are in RWF` without requiring a word boundary. Consequently `All figures are in RWFX` could produce an RWF review with complete financial fields.

A dedicated regression test first demonstrates the failure. The narrow correction adds a boundary after `RWF`, preserving case-insensitive matching, normal whitespace/punctuation and all valid existing RWF fixtures. It does not broaden currency support or change calculations. Verification is recorded below after the test/fix cycle.

### High: incomplete security mapping and a possible legacy identifier discrepancy

The importer still maps only `RW000A1JCYA` to BOK and `RW000A2DN989` to IMR. The first key has 11 characters. The CMA's **2016/2017** report, Table 2, lists BK as `RW000A1JCYA5`, I&M as `RW000A2DN989`, and Bralirwa as `RW000A1H63N6`. This historical official source confirms a discrepancy, not the current broker catalogue or why the old implementation used a shortened identifier. [CMA annual report](https://www.cma.rw/fileadmin/user_upload/CMA_Annual_Report_2016-2017.pdf#page=17), accessed 3 December 2026.

Existing synthetic/native fixtures and prior imports use the shorter BOK identifier. Replacing it, inventing aliases or changing required identifier lengths during a cleanup could break compatibility. The mapping is therefore unchanged. Tests show known supported pairs remain stable and unknown/unmapped identifiers yield a missing ticker rather than an invented company. A verified catalogue/alias migration remains separate work; a characterization test documenting an unmapped identifier is not an endorsement of that limitation.

### Medium: trailing text can be ignored by prefix captures

Shares, price and ISIN extraction capture the first non-whitespace token after their labels. A valid token followed by whitespace and extra words can leave the financial proposal unchanged. Optional reference patterns can also capture only an alphanumeric/numeric prefix before punctuation or letters.

These are format ambiguities: some legitimate PDF extractors place multiple labelled columns on one line. Simply anchoring every field to the end of the line would break existing supported layouts. New tests characterize the behavior and distinguish separated tails from malformed characters inside the captured token. No general field-boundary policy is changed here.

### Medium: market/currency checks test presence, not contradictory declarations

A complete RWF/RSE marker can coexist with a second USD/other-market marker. Presence checks do not currently model conflicting notices as duplicate field captures. The RWF suffix fix does not claim to resolve this separate ambiguity. Tests make current acceptance visible, with comments identifying it as a known gap. A future change needs explicit supported notice grammar and regression fixtures; it must not silently overwrite currency or market values.

### Medium: duplicate captures compare source text, not numeric equivalence

Equivalent values with different textual representations, such as a repeated amount written `100` versus `100.00`, can be rejected as conflicting. Exact repeated captures and case/outer-whitespace equivalents remain accepted where the existing capture helper allows them. This is fail-closed behavior; normalizing all duplicate values as numbers would be unsafe for references and identifiers. The policy is unchanged and covered by tests.

### Existing calculation and format limitations remain explicit

The existing tests retain the `floor(number + .5)` rounding rule, binary `.02` reconciliation boundary, fractional-quantity rejection, fixed comma/dot number grammar, English month aliases, missing Int-zero versus present Double-zero output, strict JSON number types, date ordering and field/warning ordering. These rules were not silently changed to make edge cases pass. See [the portability review](KMP_EQUITY_IMPORT_PORTABILITY.md).

## Test scope

The new common edge-case suite covers empty/malformed input, purchase/sale/multiple-document guards, known and unknown mappings, invalid tokens/dates/fee signs, duplicate/conflicting labels, independent total-reconciliation checks, and the identified fragile prefix/notice cases. Existing equity and portability suites remain enabled. Frozen reference tests also remain enabled; passing examples are not replaced with relaxed assertions.

Known ambiguous acceptances are named as characterizations with comments and linked findings. The unsupported-currency-code test expresses the intended rejection and must pass only after the narrow regex correction.

## Verification

All Gradle commands used the existing local JDK 21, with `JAVA_HOME=/Users/muhirwagabooreste/Library/Java/JavaVirtualMachines/ms-21.0.9/Contents/Home`.

Test-first reproduction and focused verification:

```sh
./gradlew :core:jvmTest --tests '*EquityDocumentEdgeCasesTest' --console=plain
```

- Before the regex fix: **13 tests, exactly 1 failure**, `unsupportedCurrencyCodeSuffixesMustNotInheritRwfAmounts`. The other 12 passed. Log: `/tmp/inzira-edge-cases-before-fix.log`.
- After the fix: **13 tests passed**, `BUILD SUCCESSFUL in 2s`. Log: `/tmp/inzira-edge-cases-after-fix.log`.
- Review strengthened the gross-product mismatch example by also adjusting its net total. It now isolates `shares × price = gross` rather than failing both that rule and `gross + charges = net`.

Full regression and compilation command, repeated after that test improvement:

```sh
./gradlew :core:jvmTest :core:testAndroidHostTest :core:iosSimulatorArm64Test \
  :app:shared:testAndroidHostTest \
  :app:shared:compileKotlinIosArm64 :app:shared:compileKotlinIosSimulatorArm64 \
  --console=plain
```

Final result: **BUILD SUCCESSFUL in 13s**, 88 actionable tasks (12 executed, 76 up-to-date). Log: `/tmp/inzira-edge-cases-final-verification.log`. The earlier complete run also passed in 12s. Parsed final XML results:

| Test task | Tests | Failures / errors / skips |
| --- | ---: | ---: |
| `:core:jvmTest` | 203 | 0 / 0 / 0 |
| `:core:testAndroidHostTest` | 201 | 0 / 0 / 0 |
| `:core:iosSimulatorArm64Test` | 200 | 0 / 0 / 0 |
| `:app:shared:testAndroidHostTest` | 633 | 0 / 0 / 0 |

All **13 new edge-case tests**, **20 equity characterization tests** and **8 portability tests** passed on each of the three core targets. The native test compile, link and simulator execution ran; this is not merely production compilation. Existing JVM frozen-reference tests passed without changing expected output fixtures. Shared iOS device and simulator production compilations passed; unchanged shared tests/compilations were up-to-date on the final repeat after passing in the earlier full run. Compiler/deprecation warnings remain.

Configured static checks:

```sh
./gradlew :app:androidApp:lintDebug --console=plain
python3 scripts/check-kmp-packages.py
git diff --check
```

Android lint passed in **27s**, with **0 errors and 25 warnings**: 3 `AndroidGradlePluginVersion`, 1 `GradleDependency`, 18 `NewerVersionAvailable`, and 3 `TrustAllX509TrustManager` findings in the existing Bouncy Castle 1.72 dependency JAR. These dependency findings were not suppressed or resolved by this importer change. Package/platform-import/module-DAG checks passed for **531** source/test files. Whitespace checks passed. No standalone ktlint/detekt task is configured.

No physical-device upload, OCR, backend import/deduplication or real-account test is claimed. These common tests verify extracted text and local validation, not PDF authenticity or the complete acquisition/persistence pipeline. No backend changes, company-catalogue expansion, rounding-policy changes or commits are part of this review. Ambiguous behaviors remain explicitly documented above.
