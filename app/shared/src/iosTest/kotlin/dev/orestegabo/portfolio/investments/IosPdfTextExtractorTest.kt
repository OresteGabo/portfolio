@file:OptIn(
    kotlinx.coroutines.ExperimentalCoroutinesApi::class,
    kotlinx.cinterop.ExperimentalForeignApi::class,
    kotlinx.cinterop.BetaInteropApi::class,
)

package dev.orestegabo.portfolio.investments

import kotlin.test.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.*
import platform.CoreGraphics.CGPointMake
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.PDFKit.*
import platform.UIKit.*

class IosPdfTextExtractorTest {
    @Suppress("CAST_NEVER_SUCCEEDS") // Kotlin/Native bridges strings for UIKit drawing.
    private fun pdf(marker: String, pages: Int = 1): ByteArray =
        UIGraphicsPDFRenderer(bounds = CGRectMake(0.0, 0.0, 1100.0, 1400.0))
            .PDFDataWithActions { output ->
                repeat(pages) {
                    requireNotNull(output).beginPage()
                    val lines =
                        listOf(
                            marker,
                            "Ordinary synthetic document text long enough for PDFKit extraction.",
                            "No financial format, amounts or account information is required.",
                            "The extraction component returns text independently of financial parsing.",
                        )
                    lines.forEachIndexed { index, line ->
                        (line as NSString).drawAtPoint(
                            CGPointMake(30.0, 40.0 + index * 30.0),
                            withAttributes = mapOf<Any?, Any?>(NSFontAttributeName to UIFont.systemFontOfSize(16.0)),
                        )
                    }
                }
            }
            .toBytes()

    @Test
    fun extractionReturnsTextWithoutClassifyingOrPersistingAndKeepsCallsIndependent() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val extractor = IosPdfTextExtractor()
            val bytes = pdf("FIRSTMARKER")
            val original = bytes.copyOf()
            val firstProgress = mutableListOf<String>()
            val (first, firstOcr) = extractor.extract(bytes, firstProgress::add)
            assertContains(first, "FIRSTMARKER")
            assertFalse(firstOcr)
            assertContentEquals(original, bytes)
            assertEquals(listOf("Reading page 1 of 1…"), firstProgress)
            val secondProgress = mutableListOf<String>()
            val (second, secondOcr) = extractor.extract(pdf("SECONDMARKER"), secondProgress::add)
            assertContains(second, "SECONDMARKER")
            assertFalse(second.contains("FIRSTMARKER"))
            assertFalse(secondOcr)
            assertEquals(listOf("Reading page 1 of 1…"), secondProgress)
            assertEquals(1, firstProgress.size)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun internalPageLinksAreReadableButExternalAndChainedActionsStayBlocked() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            fun linked(external: Boolean = false): ByteArray {
                val document = PDFDocument(data = pdf("INTERNALLINKMARKER").toData())
                val page = requireNotNull(document.pageAtIndex(0u))
                val link =
                    PDFAnnotation(
                        bounds = CGRectMake(10.0, 10.0, 30.0, 20.0),
                        forType = PDFAnnotationSubtypeLink,
                        withProperties = null,
                    )
                link.action =
                    if (external) PDFActionURL(requireNotNull(NSURL.URLWithString("https://example.invalid")))
                    else PDFActionGoTo(PDFDestination(page, CGPointMake(0.0, 0.0)))
                page.addAnnotation(link)
                return requireNotNull(document.dataRepresentation()).toBytes()
            }
            val extractor = IosPdfTextExtractor()
            assertContains(extractor.extract(linked()).first, "INTERNALLINKMARKER")
            assertFailsWith<IllegalArgumentException> { extractor.extract(linked(external = true)) }
            // Build the chained-action fixture as raw PDF: PDFKit cannot serialize arbitrary action maps.
            val content =
                "BT /F1 12 Tf 30 740 Td (Ordinary synthetic document text long enough for PDFKit extraction without OCR or financial parsing.) Tj ET"
            val objects =
                listOf(
                    "<< /Type /Catalog /Pages 2 0 R >>",
                    "<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
                    "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Annots [4 0 R] /Contents 5 0 R /Resources << /Font << /F1 6 0 R >> >> >>",
                    "<< /Type /Annot /Subtype /Link /Rect [10 10 40 30] /A << /S /GoTo /D [3 0 R /Fit] /Next << /S /JavaScript /JS (void) >> >> >>",
                    "<< /Length ${content.length} >>\nstream\n$content\nendstream",
                    "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>",
                )
            val raw = StringBuilder("%PDF-1.7\n")
            val offsets = objects.mapIndexed { index, value ->
                raw.length.also { raw.append("${index + 1} 0 obj\n$value\nendobj\n") }
            }
            val xref = raw.length
            raw.append("xref\n0 7\n0000000000 65535 f \n")
            offsets.forEach { raw.append(it.toString().padStart(10, '0')).append(" 00000 n \n") }
            raw.append("trailer\n<< /Size 7 /Root 1 0 R >>\nstartxref\n$xref\n%%EOF")
            assertFailsWith<IllegalArgumentException> { extractor.extract(raw.toString().encodeToByteArray()) }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun malformedAndOverLimitDocumentsDoNotPoisonTheNextExtraction() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val extractor = IosPdfTextExtractor()
            val tooManyPages = pdf("PAGE_LIMITMARKER", MAX_PDF_PAGES + 1)
            for (bytes in
                listOf(
                    byteArrayOf(),
                    "%PDF-1.7 damaged\n%%EOF".encodeToByteArray(),
                    ByteArray(MAX_PDF_BYTES + 1),
                    tooManyPages,
                )) {
                assertFails { extractor.extract(bytes) }
            }
            assertContains(extractor.extract(pdf("RECOVEREDMARKER")).first, "RECOVEREDMARKER")
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun progressCancellationPropagatesWithoutRetainingTheCallback() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val extractor = IosPdfTextExtractor()
            val cancelled = CancellationException("Synthetic caller cancellation")
            assertSame(
                cancelled,
                assertFailsWith<CancellationException> {
                    extractor.extract(pdf("CANCELLEDMARKER")) { throw cancelled }
                },
            )
            assertContains(extractor.extract(pdf("NEXTMARKER")).first, "NEXTMARKER")
        } finally {
            Dispatchers.resetMain()
        }
    }
}
