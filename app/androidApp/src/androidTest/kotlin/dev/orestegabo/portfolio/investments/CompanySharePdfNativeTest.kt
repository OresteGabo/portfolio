package dev.orestegabo.portfolio.investments

import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.test.platform.app.InstrumentationRegistry
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** Real native text extraction from synthetic PDFs; no account, network or OCR model is required. */
class CompanySharePdfNativeTest {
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
        val document = PdfDocument()
        try {
            val page = document.startPage(PdfDocument.PageInfo.Builder(1100, 1400, 1).create())
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 15f }
            text.lines().forEachIndexed { index, line -> page.canvas.drawText(line, 30f, 35f + index * 25f, paint) }
            document.finishPage(page)
            return ByteArrayOutputStream().also(document::writeTo).toByteArray()
        } finally {
            document.close()
        }
    }

    @Test
    fun nativeTextPdfsForEveryCompanyProduceSaveablePurchasesWithoutOcr() = runBlocking {
        val engine = LocalInvestmentEngine(InstrumentationRegistry.getInstrumentation().targetContext)
        try {
            for (company in companies) {
                val review = engine.run("pdf", pdf = pdf(company))
                assertEquals(company.ticker, "equity", review.text("kind"))
                assertFalse(company.ticker, review.optBoolean("usedOcr"))
                assertEquals(company.ticker, 0, review.getJSONArray("missingFields").length())
                assertEquals(company.ticker, 0, review.getJSONArray("warnings").length())
                val purchase = importedPurchaseInput(review)
                assertEquals(company.ticker, purchase.text("ticker"))
                assertEquals(company.isin, purchase.text("isin"))
                assertEquals(company.name, purchase.text("securityName"))
                assertEquals("RWF", purchase.text("currency"))
                assertEquals("2026-12-02", purchase.text("tradeDate"))
                assertEquals("2026-12-04", purchase.text("settlementDate"))
                assertEquals(100.0, purchase.optDouble("shares"), 0.0)
                assertEquals(100.0, purchase.optDouble("pricePerShare"), 0.0)
                assertEquals(171.0, purchase.optDouble("totalCharges"), 0.0)
                assertEquals(10_171.0, purchase.optDouble("netAmountPayable"), 0.0)
            }
        } finally {
            engine.destroy()
        }
    }
}
