@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package dev.orestegabo.portfolio.investments

import dev.orestegabo.portfolio.network.PortfolioDataApi
import kotlin.test.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import kotlinx.datetime.LocalDate

class ApplicationFormImportSaveTest {
    private val review
        get() =
            InvestmentDocumentRules.parse(
                """TREASURY BOND APPLICATION FORM
T-Bond n°: FXD 2/2026/7yrs DATED 16/12/2026
Tenor: 7 years
Reopen date: 16/12/2026
Settlement Date (T+2): 18/12/2026
Redemption date: 08/07/2033
""",
            )

    private inner class Fixture(private val scope: TestScope) : PortfolioImportHost {
        override var portfolio = PortfolioSnapshot()
        override val documents
            get() = portfolio.documents

        override val shareOrders = emptyList<JsonRecord>()
        override val statementItems = emptyList<JsonRecord>()
        override val canPublishPublicData = true
        override var canPublishApplicationForms = true
        override val today = LocalDate(2026, 12, 1)
        override var calendar =
            listOf(
                JsonRecord()
                    .put("id", "dec-7y")
                    .put("title", "Synthetic reopened bond")
                    .put("tenorYears", 7)
                    .put("closingBookDate", "2026-12-16")
                    .put("settlementDate", "2026-12-18")
                    .put("maturityDate", "2033-07-08"),
            )
        var failure: Throwable? = null
        var upload: JsonRecord? = null
        var uploads = 0
        var duplicate = false
        override val api =
            object : PortfolioDataApi {
                override suspend fun request(path: String, method: String, body: JsonRecord?): JsonRecord {
                    assertEquals("/api/bonds/documents", path, "Application must never create a purchase or holding")
                    if (method == "GET") return JsonRecord().put("documents", JsonList(documents))
                    assertEquals("POST", method)
                    upload = body
                    uploads++
                    return JsonRecord().put("documentId", "shared-application").put("duplicate", duplicate)
                }

                override suspend fun bytes(path: String, method: String, body: JsonRecord?): ByteArray =
                    error("No existing PDF")
            }

        override fun action(block: suspend () -> Unit) {
            failure = null
            scope.launch {
                try {
                    block()
                } catch (t: Throwable) {
                    failure = t
                }
            }
        }

        override suspend fun refreshAfterWrite(success: String) {
            assertEquals("Shared application form saved.", success)
        }

        val imports =
            PortfolioImports(
                    object : ServerSettings {
                        override fun readOrigin(): String? = null

                        override fun writeOrigin(origin: String) {}
                    },
                    StandardTestDispatcher(scope.testScheduler),
                    this,
                )
                .also { it.attach("synthetic|owner") }
        val actions =
            object : NativeActions {
                override suspend fun pickPdf(onSelected: () -> Unit): ByteArray {
                    onSelected()
                    return "%PDF-1.7\nsynthetic blank form\n%%EOF".encodeToByteArray()
                }

                override suspend fun savePdf(fileName: String, bytes: ByteArray) = false

                override fun openUrl(url: String) {}

                override fun shareText(text: String) {}
            }

        fun engine(parsed: JsonRecord) =
            object : InvestmentEngine {
                override var onProgress: (String) -> Unit = {}

                override suspend fun run(command: String, payload: JsonRecord, pdf: ByteArray?) = parsed

                override fun cancel() {}

                override fun destroy() {}
            }
    }

    @Test
    fun sharingRequiresExplicitConsentAndSavesOnlyOneSharedDocument() = runTest {
        val f = Fixture(this)
        val parsed = review
        f.imports.importPurchasePdf(f.actions, f.engine(parsed)) {}
        advanceUntilIdle()
        assertEquals(ImportState.REVIEW, f.imports.activeImportReceipt()?.state)
        assertEquals("bond-application", f.imports.activeImportReceipt()?.kind)
        f.imports.saveImportedApplicationForm(parsed, false) { fail("No consent") }
        advanceUntilIdle()
        assertNotNull(f.failure)
        assertEquals(0, f.uploads)
        var completed = false
        f.imports.saveImportedApplicationForm(parsed, true) { completed = true }
        advanceUntilIdle()
        assertNull(f.failure)
        assertTrue(completed)
        assertEquals(1, f.uploads)
        val metadata = f.upload!!.getJSONObject("metadata")
        assertEquals("Bond application", metadata.text("category"))
        assertEquals("shared", metadata.text("visibility"))
        assertEquals("dec-7y", metadata.text("calendarId"))
        assertFalse(metadata.has("purchase"))
        assertEquals(ImportState.SAVED, f.imports.activeImportReceipt()?.state)
        assertEquals("shared-application", f.imports.activeImportReceipt()?.documentId)
        assertEquals("", f.imports.activeImportReceipt()?.purchaseId)
        assertTrue(f.portfolio.purchases.isEmpty())
    }

    @Test
    fun nonOwnerOrMismatchedCalendarCannotPublish() = runTest {
        for (owner in listOf(false, true)) {
            val f = Fixture(this)
            val parsed = review
            f.canPublishApplicationForms = owner
            if (owner) f.calendar = emptyList()
            f.imports.importPurchasePdf(f.actions, f.engine(parsed)) {}
            advanceUntilIdle()
            f.imports.saveImportedApplicationForm(parsed, true) { fail("Publication must be blocked") }
            advanceUntilIdle()
            assertNotNull(f.failure)
            assertEquals(0, f.uploads)
        }
    }

    @Test
    fun duplicateUploadFinishesAsExistingWithoutAnyFinancialWrite() = runTest {
        val f = Fixture(this).apply { duplicate = true }
        val parsed = review
        f.imports.importPurchasePdf(f.actions, f.engine(parsed)) {}
        advanceUntilIdle()
        f.imports.saveImportedApplicationForm(parsed, true) {}
        advanceUntilIdle()
        assertNull(f.failure)
        assertEquals(ImportState.EXISTS, f.imports.activeImportReceipt()?.state)
        assertTrue(f.portfolio.purchases.isEmpty())
        assertTrue(f.portfolio.holdings.isEmpty())
    }
}
