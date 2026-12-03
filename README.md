# Inzira

Architecture maintenance: [responsibility and SOLID review](docs/architecture/RESPONSIBILITY_REVIEW.md).

Audit documentation: [current feature inventory](docs/CURRENT_STATE.md) · [prioritized technical debt](docs/TECHNICAL_DEBT.md) · [product roadmap](docs/PRODUCT_ROADMAP.md) · [architecture assessment](docs/architecture/ASSESSMENT.md) · [target architecture](docs/architecture/TARGET_ARCHITECTURE.md) · [implementation decisions](docs/architecture/DECISIONS.md).

Financial workflows: [document parsing](docs/DOCUMENT_PARSING.md) · [calculation policy and reference tests](docs/FINANCIAL_CALCULATIONS.md) · [reconciliation and evidence](docs/RECONCILIATION.md).
Android and iPhone investment journal built with shared Compose Multiplatform screens and Material 3. The app uses the Inzira identity; existing public links still use `https://structcapital.net`. Native API traffic connects directly to the Spring service at `https://gabo-portfolio-api-639858675564.europe-west1.run.app`; neither website hosting nor Vercel routing is in its data path. Existing legacy-origin installations reconnect with a fresh sign-in after updating. See [domain setup and cutover](docs/DOMAINS.md). The personal website and CV are excluded.

## Run

For Android, open this folder in Android Studio, sync Gradle, select `app.androidApp`, and run on Android 7.0 / API 24 or newer. For iPhone, open `app/iosApp/iosApp.xcodeproj` in Xcode and run the `iosApp` scheme. Both hosts call the same shared `App()`; the old starter screen has been removed.

The iPhone build phase also supports Android Studio’s `iosApp` configuration. It
recreates `Shared.framework` automatically after a clean, even when the IDE marks
Kotlin as prebuilt. Every build checks shared source updates through Gradle’s
incremental framework task so an existing framework cannot hide UI changes.

For everyday iPhone UI checks, select the **iosApp Fast Run** scheme. It builds the same Debug app and launches without attaching LLDB, avoiding debugger launch overhead. Use **iosApp** when you need breakpoints or debugger inspection. Compare startup by force-quitting and opening the installed app from the home screen; Xcode build, install and debugger attachment time are separate from app startup.

```sh
./gradlew :app:androidApp:assembleDebug
./gradlew :core:jvmTest :core:iosSimulatorArm64Test
./gradlew :app:shared:testAndroidHostTest :app:shared:iosSimulatorArm64Test
./gradlew :app:androidApp:lintDebug :app:androidApp:connectedDebugAndroidTest
npm ci --ignore-scripts
npm run check:reference
npm test
```

Boot an iPhone simulator before running shared iOS tests; they use native Vision services. Select a specific booted device with `-PiosTestDevice=<UDID>`.

Debug APK: `app/androidApp/build/outputs/apk/debug/androidApp-debug.apk`.

For a smaller distribution build, run `./gradlew :app:androidApp:assembleRelease`
and sign the release artifact through the normal upload-key/Android Studio workflow.
Release builds enable R8 code and resource shrinking. After removing assets, clean
`:app:shared` and `:app:androidApp` first so stale generated Compose copies are not
packaged. See the [APK size audit and package verifier](docs/APK_SIZE_AUDIT.md).

The project uses Gradle **9.7.0**, Android Gradle Plugin **9.3.1**, Kotlin/Compose compiler **2.4.21**, Compose Multiplatform **1.12.2**, Material 3 **1.12.0-alpha03**, and Lifecycle **2.11.0**. Gradle/AGP remain within the [Kotlin compatibility matrix](https://kotlinlang.org/docs/multiplatform/multiplatform-compatibility-guide.html); newer-tool update advisories are kept visible. Material3 follows the [Compose 1.12 component release set](https://github.com/JetBrains/compose-multiplatform/releases/tag/v1.12.2).

Use the wrapper and configured JDK **21**. `local.properties` must point at an Android SDK with **API 37** installed; minSdk remains **24**. Android Studio must support AGP 9.3 (Quail 2 / 2026.1.2 or newer according to the [official IDE table](https://developer.android.com/build/releases/about-agp)). The locally inspected installation is Rabbit 2 / 2026.2.2. See the [upgrade verification report](docs/quality/KMP_TOOLCHAIN_UPGRADE.md) for actual CLI/native/device results and unverified IDE/manual limits. A root `build` also compiles and links iOS targets and is much heavier than building Android alone.

## Native screens

- **Portfolio:** authenticated bond and share purchases, separate currency totals, net coupon income, scheduled past coupons, accrued income, status filters, bond details, coupon schedule, add/edit/delete bonds, and add shares.
- **Add purchase → PDF import:** a prominent portfolio action opens PDF import first. Select a BNR result or RSE equity purchase note, extract text/OCR locally, automatically fill the bond/share form, review warnings and every field, then explicitly save through the original API. PDFs are limited to 10 MB and 10 pages, matching the web importer.
- **Share purchase companies:** the shared BK Capital RSE/RWF contract importer recognizes BOK, BLR, IMR, CMR, KCB, NMG, USL, EQTY, RHB and MTNR by their published ISINs. The existing shortened BK identifier remains a compatibility alias. See [company import support and regression evidence](docs/quality/KMP_SHARE_COMPANY_IMPORT_SUPPORT.md); other broker layouts require their own tested format support.
- **BNR issuance reports:** upload a summary market results PDF from Documents or Add purchase. Review bond terms, auction totals, and every explicit coupon date, then save the report before any personal confirmation. When uploaded from a specific pending purchase, the review offers one **Save PDF and confirm purchase** action after showing the recorded allocation; otherwise saving a public report leaves purchases pending. The saved issue appears among pending bond choices and overlays matching calendar entries. Repeated uploads reuse one shared issuance record per security code/settlement date, even if the PDF bytes differ; conflicting terms return a review error. This requires the Spring API’s issuance support and Flyway V3/V4 migrations. Personal confirmations remain separate private documents.
- **Calendar:** a Monday-first month grid with selectable dates, event markers, month navigation and Today. Filter issuances or personal payments, then expand an event for dates, recorded purchases and their confirmation status, and expected coupon/principal amounts. Confirmed purchases show that no new bid is needed, including a saved-PDF badge when the personal confirmation is in Library. Pending applications are distinguished from confirmed purchases; incomplete history is checked before offering bid guidance. Uses the complete published FY 2026/2027 issuance data and active portfolio purchases. A Today status card shows currently scheduled subscriptions across all months, with green open, amber closing-today, upcoming and closed badges. Status follows Rwanda time, updates while the calendar is visible and refreshes on return to the app; the selected date does not change the current status. Closing-day labels ask users to confirm the broker deadline because the schedule provides dates only. The published schedule is bundled; it does not automatically acquire later BNR calendars.
- **PDF sharing:** Android accepts PDF Share/Open with intents; iPhone accepts PDF Open In handoffs with the current free-team signing setup. Files wait through onboarding/sign-in and use the existing type-specific import flow. Document downloads and generated reports open the native share sheet. See [PDF sharing and iPhone limitations](docs/PDF_SHARING.md).
- **Documents:** Import provides a native conversation with per-file progress, inline review, errors, retries and account-scoped history on this device. Library provides search/category filters, a native PDF reader, separate metadata details and PDF sharing. Uploading stays in Chat. See [PDF viewing](docs/PDF_VIEWING.md). Completed imports link to actual documents and bond purchases. Owner-only visibility follows the existing API. See [document import conversation](docs/DOCUMENT_IMPORT_CONVERSATION.md).
- **Stocks:** a chart-first screen with stock selection, month/year/all ranges, automatic saved-price history loading, a compact ten-company watchlist, source freshness, holding valuations and bond prices. Charts only use actual saved observations.
- **Simulator:** shared Kotlin calculation engine, contribution periods, one-time cash injections, allowed tenors, tenor coupon assumptions, fill and reinvestment rates, purchase charges, optional active RWF holdings, milestones, chart, and monthly results.
- **Learn:** bundled mobile education content with native reading blocks and search.
- **Report a problem:** an in-app form for bugs, incorrect data and other issues, available from Settings, screen menus and sign-in. Review a report, optionally include basic app details, then open an email draft to support or copy its text. No automatic report upload. See [issue reporting](docs/ISSUE_REPORTING.md).
- **About:** a native page with the theme-aware Inzira mark, GABO attribution, a short app overview, feature summaries, website and contact links, and legal/software credits. Available from Settings and the legal hub, including before sign-in.
- **Account tab:** grouped settings for Appearance, Security, Privacy, Tools, Links, Administration (owner only), and Session. Includes secure saved sign-in, device unlock, a theme selector, native simulator/education, relocated bond search, explicit browser links, account summaries and invitation management. Sign-in and invitation-token registration are shown before entering the app. Password setup and the full website remain accessible through explicit browser links; the browser has a separate session.

All product screens, navigation, ViewModel state, API rules, JSON records, date/coupon calculations, formatting, and content are shared. Android's activity and iOS's SwiftUI wrapper only host `App()`. Native file pickers, PDF export, URL opening, sharing, preferences and HTTP engines are implemented behind platform interfaces. See [the architecture map](docs/ARCHITECTURE.md) for the exact boundaries.

Calculation and document-parsing rules are shared Kotlin in `core`. Android extracts PDF text with PDFBox Android and recognizes scans with bundled, on-device ML Kit; iPhone uses system PDFKit/Vision. Both use `KotlinInvestmentEngine` and the same Compose review/simulator screens. Neither app loads JavaScript, a hidden WebView, JavaScriptCore or WebAssembly for these features. See [the Kotlin migration and verification](docs/KOTLIN_ENGINE_MIGRATION.md).

## API and privacy

The client uses the existing `/api/bonds/` endpoints and an in-memory Ktor cookie jar. Native HTTP cookie persistence and caching remain disabled. **Secure sign-in is opt-in:** select “Save sign-in” when logging in, or enable **Account → Secure sign-in** and confirm your password. It saves the password and an origin-bound session snapshot in the platform's protected store, then requires device authentication before restoring them after a process restart. When the server session expires, a device-authenticated unlock can sign in again using the saved password. Server expiry and credential revocation are respected; the app does not extend an expired cookie locally.

On iPhone, the Keychain item uses a non-migrating, passcode-bound accessibility class and a user-presence access control. Face ID, Touch ID or the device passcode authenticates access. Android uses an authenticated Keystore key that wraps a random data-encryption key; the saved record uses AES-GCM. API 30+ uses an auth-per-operation `BiometricPrompt.CryptoObject`, supporting strong fingerprint, face or iris authentication and the device PIN/pattern/password. API 24–29 uses native screen-lock confirmation and a five-second Keystore authorization window because these versions cannot combine strong biometrics and device credentials in a crypto prompt. Existing biometric-only saved records remain readable; re-enable secure sign-in to switch them to the screen-lock policy. Hardware must be configured before enabling secure sign-in. The operating system decides whether a passcode is required after a restart or biometric lockout.

Leaving the app locks a remembered account, drops the live API session and private records, and invalidates native authentication material. Native privacy covers hide the app during inactivity. Pending OS authentication and document-picker flows are allowed to finish rather than being interrupted by their own lifecycle transitions. Sign-out removes the saved sign-in even if the logout network call fails; turning the option off removes the saved record while keeping the current in-memory session. If the saved password stops working, it is forgotten and the password sign-in screen is shown.

Apple Passwords website sharing is a separate opt-in build capability: when enabled with a compatible provisioning profile, successful manual sign-in/registration offers to save the website login in Apple Passwords. It is disabled by default for Personal Team signing; the app’s protected remembered sign-in and native AutoFill field hints remain available. iOS fields have explicit username/password/new-password input traits for AutoFill. Android commits its AutoFill form after accepted authentication. A password-manager decline or save failure does not reject a valid login, and signing out does not delete the Apple Passwords entry. Website association and matching device signing are required; see [Apple Passwords setup](docs/APPLE_PASSWORDS.md).

Without secure sign-in, credentials and cookies stay in memory and another process requires manual sign-in. Investment records and invitations are not saved as offline account data. Preferences contain connection configuration, theme, a non-secret saved-sign-in marker and account-scoped import receipts (filenames, statuses and record identifiers), never saved PDF bytes, extracted amounts, passwords or tokens. Connection details are not shown in the end-user interface. Android backup is disabled. Exported PDFs are saved only where the user explicitly chooses.

The app connects to the configured production API automatically, without exposing a server editor. The default server requires HTTPS; release builds reject HTTP. Internal debug configuration still supports local emulator development and tests. API errors appear visibly; the app never supplies fabricated holdings or market prices.

BNR issuance imports also require the updated separate Spring backend; see [issuance import setup](docs/BOND_ISSUANCE_IMPORT.md). Private web files and credentials were not copied into the app.

## Independent Kotlin mobile engine

The mobile app owns its sources and content. Shared Kotlin `InvestmentDocumentRules` recognizes BNR personal confirmations/public issuance results, BK share purchase contracts and BK statements. `InvestmentProjection` implements the monthly simulator. Native adapters only extract PDF text/OCR and forward it to those rules. Normal Android/Xcode builds need no website checkout or Node installation.

Learn blocks are maintained in `app/shared/src/commonMain/composeResources/files/education.json`. The signed-in app calls the separately deployed Spring service directly; keep that backend and its database available. Optional website links and website password association are external conveniences.

The retired TypeScript/JavaScript engine and PDF/OCR libraries remain **only under `tests/reference-engine`**, outside mobile source sets. This preserves the original test suite and an independent comparison reference. The app does not package these files. Optional reference checks use Node 22+ and the compiler pinned in this repository:

```sh
npm ci --ignore-scripts
npm run check:reference
npm test
```

Do not edit the archived reference or frozen expected outputs to hide a Kotlin regression. New financial/parser behavior requires deliberate native tests. See [Kotlin migration](docs/KOTLIN_ENGINE_MIGRATION.md) and [website independence](docs/WEBSITE_INDEPENDENCE.md).

## Verification limits

Shared tests run on JVM, Android, and iOS and cover API origin/cookie behavior, server errors, coupon boundaries, response limits, session expiry, account isolation and duplicate-action prevention. Native adapter tests cover Android PDFBox/local OCR and iOS PDFKit/Vision feeding shared Kotlin. Kotlin migration tests compare 357 parser cases and every monthly field/summary of 17 simulator scenarios with frozen original-engine outputs. The archived JavaScript tests run separately as a reference. Emulator tests use synthetic records, never production account credentials. Secure sign-in tests include process/device restart, system authentication, session renewal, cancellation, corrupt saved data, and local logout cleanup using synthetic accounts. Physical biometric hardware and real account credentials were not used. Real account login, private document downloads, broker-specific PDF scans, and production changes still require account-specific confirmation.

The Android APK and Xcode iPhone application are built from the same shared source. Current checks and runtime previews are recorded in [verification notes](docs/VERIFICATION.md).

Branded support, privacy and security contacts are documented in [email setup](docs/EMAIL.md); their source values live in `docs/legal/content.json`.

Documents also lists virtual Inzira annual reports. They are generated locally on download, with a PDF cover and brand badge; no report/document row is stored in the backend. Completed years cover 1 January–31 December and the current year is explicitly year to date. Transactions are restricted to the period; earlier positions are carried into the closing portfolio estimate. Only official share prices dated within the reporting year are used, and missing prices/disposal history leave the complete valuation unavailable. Current saved quantities/statuses are disclosed as a reconstruction rather than a frozen historical statement.

The first-run introduction presents four native, swipeable pages: portfolio overview, PDF import/review, calendar reminders and annual reports. It reuses the supplied theme-specific illustration assets, supports English/French, offers Skip and a direct sign-in shortcut, and remembers completion per device. When needed, onboarding appears immediately from the local completion flag while session and portfolio initialization continue behind it. A session response does not dismiss the tour; finishing reuses the already-loading app model. Existing authenticated/locked sessions are preserved. Replay it from Settings → About → Replay introduction. Programmatic page transitions respect reduced motion; content scrolls independently of the fixed navigation controls on small screens or at larger text sizes.

Bond month reminders, live subscription status, and remote-delivery activation are documented in [Bond month reminders](docs/BOND_MONTH_REMINDERS.md).
