@file:OptIn(
    kotlinx.coroutines.ExperimentalCoroutinesApi::class,
    kotlinx.cinterop.ExperimentalForeignApi::class,
    kotlinx.cinterop.BetaInteropApi::class,
)

package dev.orestegabo.portfolio.investments

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import platform.CoreGraphics.CGPointMake
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSString
import platform.UIKit.*

/** Real PDFKit text extraction from synthetic PDFs; OCR/scans are covered by existing native tests. */
class IosCompanySharePdfNativeTest {
    private data class Company(val ticker: String, val isin: String, val name: String)

    private val companies =
        listOf(
            Company("BOK", "RW000A1JCYA5", "BANK OF KIGALI GROUP PLC"),
            Company("IMR", "RW000A2DN989", "I&M BANK RWANDA PLC"),
            Company("BLR", "RW000A1H63N6", "BRALIRWA PLC"),
            Company("CMR", "RW000A2QAPH5", "CIMERWA PLC"),
            Company("KCB", "KE0000000315", "KCB GROUP PLC"),
            Company("NMG", "KE0000000380", "NATION MEDIA GROUP PLC"),
            Company("USL", "KE0000000489", "UCHUMI SUPERMARKETS PLC"),
            Company("EQTY", "KE0000000554", "EQUITY GROUP HOLDINGS PLC"),
            Company("RHB", "ZAE000244737", "RH BOPHELO PLC"),
            Company("MTNR", "RW000A3CNNB4", "MTN RWANDACELL PLC"),
        )

    @Suppress("CAST_NEVER_SUCCEEDS") // Kotlin/Native bridges strings for UIKit drawing.
    private fun pdf(company: Company): ByteArray {
        val text =
            """
            BK CAPITAL
            EQUITY PURCHASE CONTRACT NOTE : SYNTHETIC-NATIVE#01
            Trade Date : 02-Dec-2026 Security Name : ${company.name}
            Settlement Date : 04-Dec-2026 ISIN Code : ${company.isin}
            No. of Shares : 100
            Exchange : RSE Price : 100.00
            Gross Consideration 100 @ 100.00 10,000.00
            Brokerage Commission 1.5000% 150.00
            RSE Transaction Fee 0.1400% 14.00
            CSD Transaction Levy 0.0500% 5.00
            CMA Transaction Fee 0.0200% 2.00
            Total Charges 171.00
            NET AMOUNT PAYABLE 10,171.00
            All figures are in RWF
        """
                .trimIndent()
        return UIGraphicsPDFRenderer(bounds = CGRectMake(0.0, 0.0, 1100.0, 1400.0))
            .PDFDataWithActions { output ->
                requireNotNull(output).beginPage()
                text.lines().forEachIndexed { index, line ->
                    (line as NSString).drawAtPoint(
                        CGPointMake(30.0, 40.0 + index * 30.0),
                        withAttributes = mapOf<Any?, Any?>(NSFontAttributeName to UIFont.systemFontOfSize(16.0)),
                    )
                }
            }
            .toBytes()
    }

    @Test
    fun nativeTextPdfsForEveryCompanyProduceSaveablePurchasesWithoutOcr() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val engine = IosInvestmentEngine()
        try {
            for (company in companies) {
                val review = withContext(Dispatchers.Default) { engine.run("pdf", pdf = pdf(company)) }
                assertEquals("equity", review.text("kind"), company.ticker)
                assertFalse(review.optBoolean("usedOcr"), company.ticker)
                assertEquals(0, review.getJSONArray("missingFields").length(), company.ticker)
                assertEquals(0, review.getJSONArray("warnings").length(), company.ticker)
                val purchase = importedPurchaseInput(review)
                assertEquals(company.ticker, purchase.text("ticker"))
                assertEquals(company.isin, purchase.text("isin"))
                assertEquals(company.name, purchase.text("securityName"))
                assertEquals("RWF", purchase.text("currency"))
                assertEquals("2026-12-02", purchase.text("tradeDate"))
                assertEquals("2026-12-04", purchase.text("settlementDate"))
                assertEquals(100.0, purchase.optDouble("shares"))
                assertEquals(100.0, purchase.optDouble("pricePerShare"))
                assertEquals(171.0, purchase.optDouble("totalCharges"))
                assertEquals(10_171.0, purchase.optDouble("netAmountPayable"))
            }
        } finally {
            engine.destroy()
            Dispatchers.resetMain()
        }
    }
}
