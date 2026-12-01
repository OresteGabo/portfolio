# Android package size audit

## Implemented optimization — 1 December 2026

The approved change reduces distribution size through release packaging, preserving features, application code, images and offline PDF/OCR. The ARM64 release is now **22.05 MB**, compared with the original **76.54 MB universal debug APK**. These are actual built APK sizes, not estimates. The larger debug build remains available for development.

### Measured results

| Artifact | Before (bytes) | After (bytes) | After MB | After MiB |
| --- | ---: | ---: | ---: | ---: |
| ARM64 release | 26,186,023 | 22,047,086 | 22.05 | 21.03 |
| ARMv7 release | — | 17,764,488 | 17.76 | 16.94 |
| x86 release | — | 22,543,572 | 22.54 | 21.50 |
| x86_64 release | — | 22,608,661 | 22.61 | 21.56 |
| Universal release | 56,272,361 | 52,133,424 | 52.13 | 49.72 |
| Default universal debug | 76,544,548 | 76,546,621 | 76.55 | 73.00 |

MB means 1,000,000 bytes; MiB means 1,048,576 bytes. The ARM64 release is **71.2% smaller** than the original universal debug APK. This combines the existing release shrinker, one-architecture delivery and the newly removed unused tables; it is not solely a source-code cleanup gain. Debug's compressed payload category totals are unchanged; its 2,073-byte archive difference is overhead. No debug-size reduction is claimed.

### Packaging changes and preservation evidence

- `app/androidApp/build.gradle.kts` adds opt-in `-PsplitApks=true` for separate `armeabi-v7a`, `arm64-v8a`, `x86` and `x86_64` release APKs. Without that property, Android Studio/debug and universal release builds retain their normal behavior. The opt-in flag also splits debug APKs if explicitly passed to a debug task.
- Release packaging excludes exactly five proven-unused BouncyCastle Picnic/SIKE parameter tables listed in the baseline below. R8 had already removed all their corresponding algorithms and table loaders. Their compressed payload was 4,138,070 bytes; ZIP-entry overhead accounts for the slightly larger total APK saving of 4,138,937 bytes. Other crypto providers/resources remain. Recheck R8 usage/mapping evidence and PDF regressions before changing these exclusions or upgrading the PDF/crypto dependencies.
- Comparing baseline and optimized universal releases found **only those five removals, no additions, and all 640 retained entries byte-identical**. This includes DEX, manifest, Android resources, native libraries, offline models, PDF fonts/maps, photography, logos and animations. Each split also has 631 entries identical to the optimized universal, excluding only the other three architectures’ libraries.
- No production Kotlin/Swift, financial calculations, API contracts, dependency versions, images, signing credentials or iOS files changed. The 3D logo, notifications, widgets and offline first-use OCR remain bundled.
- `bundleRelease` still contains native libraries for all four architectures, confirmed from the actual AAB. The AAB is 33,689,903 bytes; raw AAB size includes metadata and is not a user's download size.
- The package reporter checks every split against AGP's exact output metadata, requires its declared native architecture and offline OCR payload, rejects the five tables/retired runtime/developer tooling, and enforces a **30 MiB per-ABI release budget**. Nine reporter regression tests were added.
- CI builds the normal AAB, then the split APKs in a separate invocation, then verifies them. Only the small JSON size report is added to the existing artifact upload; no additional APK archives, paid runner types or retention increases were introduced. The extra build/check consumes ordinary CI execution time.

Hashes, archive comparisons, architecture coverage and verification results are recorded in [the optimization evidence](quality/evidence/2026-12-01/apk-size-optimization.json). The original baseline evidence remains separate.

### Build and distribution

```sh
# Android Studio / development: unchanged universal debug build
./gradlew :app:androidApp:assembleDebug

# Release App Bundle: all architectures, Play selects device payloads
./gradlew :app:androidApp:bundleRelease

# Direct distribution: one complete release APK per supported architecture
./gradlew -PsplitApks=true :app:androidApp:assembleRelease
python3 scripts/apk-size-report.py \
  --split-metadata app/androidApp/build/outputs/apk/release/output-metadata.json \
  --verify-release --max-mib 30 \
  --json app/androidApp/build/outputs/apk/release/size-report.json

# Optional universal release, when one APK for all architectures is needed
./gradlew :app:androidApp:assembleRelease
```

Split APKs are generated under `app/androidApp/build/outputs/apk/release/`, for example `androidApp-arm64-v8a-release-unsigned.apk`. Use the recipient device's ABI; ARM64 was validated on the disposable ARM64 emulator, not newly checked on the Honor. These release APKs are **unsigned** until the existing release-signing workflow is used. Do not send an unsigned APK as an installable build. QA signed only an external temporary copy with the standard debug certificate; no shipping signing configuration changed.

The ready-to-share **local testing** APK is `app/androidApp/build/outputs/apk/debug/Inzira-share.apk`: **52,191,391 bytes (52.19 MB)**, containing all four supported architectures. It is an optimized release copied into the familiar debug output folder for convenience; the usual `androidApp-debug.apk` remains a development build. This named copy is a local artifact, not automatically regenerated by `assembleDebug` or committed to Git.

The sharing APK uses the same local Android debug certificate as the current debug APK, not a production/store key. APK signatures, certificate match, application ID/version and 16 KiB native alignment were verified. Every original release archive entry is byte-identical; only normal signing metadata was added, explaining the small size increase versus the unsigned measurements above. It was not newly installed on a physical phone; its application payload matches the release already exercised on the disposable emulator. Temporary QA copies, synthetic files and logs were removed after their results were captured here and in the evidence JSON.

**AGP compatibility:** the first attempt to combine `-PsplitApks=true`, APK assembly and AAB packaging failed at `packageReleaseBundle`: AGP 9.3 cannot consume multiple shrunk-resource APK outputs for one bundle (issue 402800800). The supported verified sequence builds the AAB **without** the split flag and assembles split APKs separately. R8 and resource shrinking remain enabled; CI follows this sequence. Do not pass `-PsplitApks=true` to `bundleRelease`.

### Verification of the implemented change

Commands ran with the local Microsoft JDK 21 selected through `JAVA_HOME`; no toolchain upgrade was made.

| Check | Exact command / scope | Result |
| --- | --- | --- |
| Unit/host tests, full release lint, AAB and debug APKs | `./gradlew :core:jvmTest :core:testAndroidHostTest :app:shared:testAndroidHostTest :app:androidApp:lintRelease :app:androidApp:bundleRelease :app:androidApp:assembleDebug :app:androidApp:assembleDebugAndroidTest --console=plain` | Build passed, 1m36s. XML: 162 core JVM, 160 core Android host and 633 shared Android host tests; zero failures/errors/skips. Some Gradle tasks were up-to-date or cached, not all tests freshly executed. |
| Split release assembly | `./gradlew -PsplitApks=true :app:androidApp:assembleRelease --console=plain` | Passed, 2s; repeated after the universal comparison to leave split output metadata active. |
| Default universal release assembly | `./gradlew :app:androidApp:assembleRelease --console=plain` | Passed, 2s; optional universal behavior preserved. |
| All split contents/size | Reporter command above | All four passed ABI, required payload and 30 MiB checks. |
| Python script suite | `python3 -m unittest discover -s scripts/tests -p 'test_*.py'` | 53 passed, including nine new package/report regression tests. |
| Package boundaries | `python3 scripts/check-kmp-packages.py` | Passed, 528 source/test files. |
| UI architecture guard | `python3 scripts/check-kmp-ui.py` | Passed. |
| Color synchronization | `python3 scripts/sync-design-colors.py --check` | Passed. |
| Offline native device regressions | Existing `NativePdfPolicyTest`, `GuestPdfNativeTest`, `LocalEngineResilienceTest`, `LocalEngineTest` on disposable ARM64 API 36.1 emulator with no default network | All seven tests passed, 17.487s; direct instrumentation (not Orchestrator), assertions and security/lifecycle tests unchanged. |
| Working diff | `git diff --check` | Passed. |

The device-test invocation was:

```sh
adb -s emulator-5560 shell am instrument -w -r \
  -e class dev.orestegabo.portfolio.investments.NativePdfPolicyTest,dev.orestegabo.portfolio.investments.GuestPdfNativeTest,dev.orestegabo.portfolio.investments.LocalEngineResilienceTest,dev.orestegabo.portfolio.investments.LocalEngineTest \
  dev.orestegabo.portfolio.test/androidx.test.runner.AndroidJUnitRunner
```

Full release lint completed with **zero errors and 21 warnings**: 18 tool/dependency version notices and three trust-manager warnings in the unchanged upstream `bcpkix-jdk15to18:1.72` JAR. This size change does not suppress those warnings or assert that all warnings are resolved. Existing dependencies and their reachable code are unchanged.

### Actual optimized minified-release runtime check

A copy of the exact 22,047,086-byte ARM64 release was signed with the standard local debug certificate outside the repository, signature v2/v3 verified, and installed on the disposable ARM64 emulator. No user account or real financial file was used. Wi-Fi/data were disabled and there was no default network. The installed package reported ARM64 with no `DEBUGGABLE` flag, and its final crash buffer was empty.

- Signed fixtures exercise passive-signature document structure compatibility, not cryptographic signature authenticity.
- Guest startup and a synthetic signed text-PDF import reached review with the correct security, dates, 500 shares at RWF 670, RWF 5,728.5 fees and RWF 340,728.5 total. Original preview opened page 1/1; consent and save succeeded.
- AES-256-encrypted, malformed and active-action PDFs each produced a controlled error. The app remained usable through all three sequential errors without a restart.
- An image-only PDF then reached review **offline**, displayed the OCR warning and recovered the same exact financial values. Original preview opened page 1/1. Linking it to the existing synthetic purchase and saving preserved the single RWF 340,728.5 investment total; the Library held two distinct original documents rather than two investments.
- Preview navigation/page semantics were checked, but preview pixels were not visually verified: production screenshot protection correctly blocked capture. No privacy setting or test assertion was weakened.
- The emulator initially displayed one **System UI** ANR dialog, resolved by choosing Wait. No Inzira crash was observed. This environment interruption is recorded rather than attributed to the app or silently omitted.

The final diff was independently reviewed with no blockers. The backend worktree remains clean. No iOS runtime/build checks or physical Honor checks are claimed for this Android-only packaging change. The full UI/screenshot/performance matrix was not rerun. Runtime smoke coverage was ARM64 only; the other ABI packages passed payload/content checks. Generated APKs and signing material are excluded from the source commit.

## Baseline audit — before the approved optimization

This retained baseline records the initial read-only inspection. Its proposed/unimplemented statuses describe that stage; the implemented results and current build instructions are above.

The reported **76.5 MB** is the current **universal debug APK**, exactly **76,544,548 bytes**. Its largest costs are bundled offline OCR for four processor architectures and unshrunk debug code. This audit covers the shipped Android app, shared/core code boundaries, all packaged resources, runtime dependency graph, shrinker configuration, old/test asset leakage and existing size checks. The Spring backend and website are not Android runtime dependencies and were not modified.

Source: mobile commit `da56a17028d59876ee2eead504c353e7cdd63c13`. Exact artifact hashes, ZIP category totals and the comparison's byte-identity checks are in [the evidence JSON](quality/evidence/2026-12-01/apk-size-audit.json). MB below means 1,000,000 bytes; MiB means 1,048,576 bytes. APK file size, installed storage and store download size are different metrics.

### Measured baseline builds

| Artifact | Bytes | MB | MiB | Status |
| --- | ---: | ---: | ---: | --- |
| Universal debug | 76,544,548 | 76.54 | 73.00 | Actual existing debug APK matching the question |
| Universal release | 56,272,361 | 56.27 | 53.67 | Fresh current-source release build |
| ARM64 release | 26,186,023 | 26.19 | 24.97 | Actual comparison build using an external temporary Gradle init script |

Release already enables R8 full mode and Android resource shrinking in `app/androidApp/build.gradle.kts`; `proguard-rules.pro` has no blanket keep-all or optimization-disabling rules. The official Android analyzer confirms R8 is disabled for debug and enabled in full mode for the fresh release. Compressed DEX shrinks from **23,033,260 bytes** to **3,628,191 bytes**. Debug code includes unoptimized dependency bytecode, not just handwritten investment code.

The ARM64 comparison changes packaging only: **all 636 retained archive entries are byte-identical** to the universal release, including code, resources and ARM64 native libraries. Only nine native-library entries for other ABIs are omitted. Offline PDF reading/OCR, notifications, widgets, biometrics, privacy controls, animations and financial features remain in the payload. This is a package-content comparison, not a new runtime certification. It saves **30,086,338 bytes** versus universal release and **50,358,525 bytes (65.8%)** versus debug.

The comparison is unsigned and supports ARM64 devices only. It is not a universal replacement or a ready-to-share signed APK. The connected Honor was unavailable during the read-only ABI query, so its exact current ABI was not newly verified. Other Android architectures must retain their own supported APK or use App Bundle delivery.

### Where the debug APK's bytes go

| Compressed ZIP payload | Bytes | MB |
| --- | ---: | ---: |
| Native libraries, all four ABIs | 41,093,952 | 41.09 |
| DEX code | 23,033,260 | 23.03 |
| Android resources/metadata and library root resources | 5,395,881 | 5.40 |
| Compose app assets | 3,682,632 | 3.68 |
| Dependency assets, including PDFBox and OCR models | 3,103,933 | 3.10 |

Archive entries do not include ZIP headers, signing/alignment padding and central-directory overhead, so category sums are slightly below total APK size. The native libraries are stored uncompressed in the APK for direct native loading.

Of the native payload, **41,033,660 bytes** are `libmlkit_google_ocr_pipeline.so`. Total native bytes by architecture are:

| ABI | Native bytes | MB |
| --- | ---: | ---: |
| arm64-v8a | 11,081,752 | 11.08 |
| armeabi-v7a | 6,793,608 | 6.79 |
| x86 | 11,575,480 | 11.58 |
| x86_64 | 11,643,112 | 11.64 |

`app/shared/build.gradle.kts` intentionally uses bundled `com.google.mlkit:text-recognition:16.0.1`. `AndroidPdfTextExtractor` invokes it when native text extraction is insufficient. It works offline without a first-use model download. The model assets themselves are much smaller than the native engine copies. There is no separate 3D/game engine in this native payload.

### Prioritized optimization findings

1. **High impact, low product risk: distribute optimized per-device builds.** For direct sharing, generate release APKs per supported ABI and select the correct one for the phone. For Play distribution, use the existing release AAB so Play selects the user's ABI, density and languages. Keep a universal APK optional for convenience, rather than making it the default file friends receive. The measured ARM64 release is 26.19 MB with unchanged retained payloads. Normal release signing and release-device regression checks still apply; no signing configuration was changed by this audit.

2. **Concrete dead-resource cleanup candidate: 4,138,070 compressed bytes.** Both fresh releases still contain five BouncyCastle parameter tables: `org/bouncycastle/pqc/crypto/picnic/lowmc.properties` and `org/bouncycastle/pqc/crypto/sike/p434.properties`, `p503.properties`, `p610.properties`, `p751.properties`. Their raw total is 8,164,531 bytes. Current R8 `usage.txt` lists all 20 Picnic and all 20 SIKE classes removed, including their table loaders; `mapping.txt` has zero retained class mappings for those packages. Narrow exclusions of those exact resources are a high-confidence candidate. Do not remove the whole BouncyCastle dependency: PDFBox uses its security provider. Apply only with native text/scanned/signed/encrypted/malformed PDF regression coverage. **No exclusion was applied here.** Subtracting the measured table payload projects an ARM64 APK near **22.05 MB**, before ZIP overhead differences; this is a projection, not a built/tested optimized artifact.

3. **Improve size regression checks and documentation.** `scripts/apk-size-report.py --verify-release` already checks that legacy JS/WASM is absent, offline OCR models remain, the active photo remains and developer Compose tooling is absent. It accepts a size budget but current CI does not run this APK gate: it builds/tests/lints a release AAB. Reintroduce a gate appropriate to the chosen per-ABI release baseline, and track native ABIs and orphan-resource absence. An AAB includes metadata and compression choices, so its raw size is not a user's installed/downloaded size. The older 30 MiB universal budget and historical 24 MiB figures below describe the retired WebView/Tesseract architecture and are not the current universal-package baseline.

4. **Lower-priority visual/memory optimization: sign-in photo.** The active photo is 3024×4032 and 1,937,453 bytes. It was already optimized losslessly; maintaining exact decoded pixels limits further lossless savings. Resizing or visually tuned encoding could save more, but requires visual review across supported sizes and crops. Its full RGBA pixel budget is 48,771,072 bytes (~46.5 MiB), not a measured heap/RSS cost. Profile actual decoding before claiming a memory improvement.

5. **Negligible cleanup candidates:** two old generated wordmark vectors contribute 2,952 compressed bytes, and eleven retired OCR/PDF notice files contribute 27,918 bytes. Their generators/validators or attribution obligations must be reviewed together. These roughly 31 KB of candidates do not explain a 76.5 MB APK. `.DS_Store` files found in source are not in the APK.

### Assets, features and dependencies to preserve

All 20 onboarding PNGs total **587,562 bytes**. Three active wordmark rasters total **394,841 bytes**, and investment logos total **219,202 bytes**. The spinning dashboard logo is procedural Compose Canvas/mesh code in `DashboardBrandMark`, `InziraInitialMesh` and `InziraMetalFrame`; it has no bundled model, video or 3D engine. The prior lossless photo/onboarding work remains documented in [KMP_IMAGE_ASSET_OPTIMIZATION.md](quality/KMP_IMAGE_ASSET_OPTIMIZATION.md).

No large unused visual asset was identified. Main APKs contain no PDF fixtures, screenshot goldens, Java/Kotlin source, retired JavaScript/WebAssembly engine, backend/website files, bundled videos or GIFs. The separate instrumentation APK is not part of the application APK. iOS-only AppIcon assets are not in Android's package. Repository test/reference files can be large on disk without contributing to APK size.

The runtime graph contains Android app/shared/core only. Firebase Messaging is used for push; AppCompat/FragmentActivity/biometric support authentication; HiddenApiBypass supports capture protection; PDFBox supports native extraction/structure checks. No backend Netty/logback, Skiko or Firebase Analytics runtime inclusion was found. Repeated dependency declarations resolve to one artifact and are not duplicate packaged copies. Splitting a large Kotlin class is a maintainability improvement, but will not address the dominant native/dependency payload.

Avoid blindly deleting PDFBox CMaps or its fallback font: the debug artifact includes approximately 1.82 MB of PDFBox assets, including 92 encoding maps. CID fonts can require those maps even in English/French PDFs. Removing them requires format-specific evidence and regression tests.

Switching from bundled OCR to the smaller Google Play-services variant is a product trade-off: it introduces model-download/first-use requirements and depends on Play services. This can conflict with offline import and devices without usable Play services. Replacing the PDF/OCR framework or forcing native-library compression is not the first step; compression can exchange smaller APK files for extraction/storage/startup costs, and Play delivery already uses transport compression.

### Commands and verification

- Official Android CLI `android analyze <debug APK> --format=json`: completed; reports R8 disabled and 59,304,236 uncompressed DEX bytes. Fresh release optimization analysis: R8/full mode enabled, 7,350,208 uncompressed DEX bytes.
- `JAVA_HOME=<local JDK21> ./gradlew :app:androidApp:assembleRelease --console=plain`: **passed in 1m19s**, including the release vital-lint build steps (`/tmp/inzira-apk-size-release.log`). This does not claim a newly executed full `lintRelease` or unit/device suite.
- `JAVA_HOME=<local JDK21> ./gradlew --no-configuration-cache -I /tmp/inzira-apk-size-audit/arm64.init.gradle :app:androidApp:assembleRelease --console=plain`: **passed in 1s**. The external script changes only the comparison build's ABI filter; tracked Gradle configuration is unchanged.
- Re-ran normal `:app:androidApp:assembleRelease` without the init script: **passed in 1s**, restoring the standard universal output at its original path (`/tmp/inzira-apk-size-restore.log`). The ARM64 comparison remains under `/tmp/inzira-apk-size-audit/` only.
- Existing release-package verifier passed on universal release. It also passed on ARM64 release with the existing `--max-mib 30` budget. All 636 retained ARM64 entries were checked byte-for-byte against universal release. Debug APK remains unchanged at 76,544,548 bytes.
- No production code, dependencies, assets, signing settings or device installations changed. No runtime/performance tests were run for this documentation-only audit. The proposed orphan-table exclusions and further photo changes remain unimplemented and require their own verification. Audit report/evidence only; no commit or push.

Official references (accessed 1 December 2026): [APK splits](https://developer.android.com/build/configure-apk-splits), [size reduction / App Bundles](https://developer.android.com/topic/performance/reduce-apk-size), [bundled versus downloaded OCR](https://developers.google.com/ml-kit/vision/text-recognition/v2/android). Android Knowledge Base search/fetch was also used for the current ABI guidance.

## Historical cleanup — superseded package architecture

The retained notes below describe the earlier WebView/PDF.js/Tesseract package and its then-measured results. They are historical evidence, not current build instructions or a current APK-size claim. The production importer now uses native PDFBox/ML Kit with shared Kotlin rules; current measurements and recommendations are above.

The workspace's pre-cleanup APKs were 99.18 MiB (debug) and 88.22 MiB
(release). They bundled full-resolution unused photographs, redundant OCR
engine builds, and unshrunk dependency code. A clean optimized release is
24.44 MiB, about 72% smaller. The final debug APK is 41.04 MiB, about 59%
smaller than its previous 99.18 MiB.

## What changed

- Removed ten unreferenced Kigali photographs and ten obsolete static
  onboarding images. Removed the unused Compose template graphic. Total
  source drawable removal: 38.51 MiB. The active sign-in and dashboard photos,
  logos, and animated onboarding layers remain.
- Removed standalone Tesseract Wasm payloads that were duplicated inside the
  embedded `.wasm.js` files, and legacy OCR cores that the OEM 1 importer never
  requests. Kept baseline, SIMD, and relaxed-SIMD LSTM engines, the original
  English model, PDF.js codecs/fonts, and upstream license notices. OCR stays
  local and offline, with its existing model and engine selection.
- Enabled R8 minification and Android resource shrinking for release. Explicit
  keep rules protect the JavaScript bridge methods called by the local engine.
  Release mapping files remain under `app/androidApp/build/outputs/mapping/release/`.
- Removed unused Compose tooling/preview dependencies. Replaced the extended
  Material Icons dependency with the 75 upstream icon definitions actually
  referenced by this project, preserving vector geometry, mirroring, and
  Apache license headers. Common icons/builders still use `material-icons-core`.
- Removed uncalled legacy review/entry surfaces and guest/evidence helpers.
  Current import conversations, reconciliation, native PDF operations, server
  code, financial calculations, tests, and design source packs remain.
- Restricted asset sync scripts so they do not restore removed OCR or static
  onboarding payloads on the next regeneration.

## Release APK payload

| Category | Before (MiB) | After (MiB) |
| --- | ---: | ---: |
| Photography | 40.06 | 2.43 |
| OCR cores | 16.01 | 4.19 |
| English OCR model | 10.40 | 10.40 |
| DEX code | 16.03 | 2.69 |
| PDF import runtime | 2.61 | 2.61 |
| Shared UI/data assets | 1.73 | 1.18 |
| Android resources/metadata | 1.14 | 0.71 |
| Native libraries | 0.06 | 0.06 |

Values are compressed ZIP payloads; archive overhead means their sum differs
slightly from APK file size. The comparison baseline is the existing workspace
artifact captured before cleanup, not a newly rebuilt historical checkout.

## Build and prevent regressions

Compose's generated resource copies retained deleted files during incremental
builds. Clean once after this cleanup to avoid packaging stale photographs:

```sh
./gradlew :app:androidApp:clean :app:shared:clean :core:clean
./gradlew :app:androidApp:assembleRelease
python3 scripts/apk-size-report.py \
  app/androidApp/build/outputs/apk/release/androidApp-release-unsigned.apk \
  --verify-release --max-mib 30
```

The verifier checks package size, exact OCR core selection, the offline model,
required photography, and absence of a developer preview adapter. Use the
release APK or a release App Bundle for distribution. Debug APKs deliberately
retain debugging information and unoptimized runtime code. Without upload-key
configuration, the generated release APK is unsigned; sign it through the
normal Android Studio/release signing workflow before distributing it.

When adding icons, regenerate the curated set using
`scripts/sync-material-icons.py` and the official version 1.7.3 sources JAR.

Android's official guidance describes [R8 optimization](https://developer.android.com/topic/performance/app-optimization/enable-app-optimization)
and [APK size reduction](https://developer.android.com/topic/performance/reduce-apk-size).
Tesseract documents [automatic core selection](https://github.com/naptha/tesseract.js/blob/master/docs/api.md);
all LSTM variants selected by the current importer remain bundled.

## Validation

- Clean debug/release APK builds and release lint passed.
- Shared Android host tests: 385 passed; core JVM tests: 70 passed.
- JavaScript parser/calculation tests: 82 passed; script tests: 9 passed.
- Three existing device regressions passed in a disposable read-only emulator:
  local projections, text-PDF import, and a complete private import workflow
  including scanned-PDF OCR, review, save, preview, duplicates, and malformed input.
- A temporary copy of the optimized release was signed with the local Android
  debug certificate for QA only. After fresh guest startup with the emulator in
  airplane mode, the actual document picker imported a synthetic share-purchase
  PDF and opened the populated review form. Nothing was confirmed or uploaded.
  This verifies the minified WebView bridge and common parser in the release app.
- The baseline embedded OCR core initialized successfully without any separate
  `.wasm` file, and its existing English model initialized successfully.
- Shared iOS simulator Kotlin compilation passed after the source/icon cleanup.
- Package verification passed with a 30 MiB release budget. The active drawable
  scan found no remaining unreferenced candidates.

An early device-test attempt was interrupted while generated build outputs were
being cleaned and the emulator reported a native class-loading crash. The final
clean-build device run completed all three tests with zero failures. This is why
release size and validation above use the clean final artifacts.
