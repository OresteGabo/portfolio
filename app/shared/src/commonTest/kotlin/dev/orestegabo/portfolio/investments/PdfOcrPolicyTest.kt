package dev.orestegabo.portfolio.investments

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Golden cases retain both native extractors' existing fallback and raster policies. */
class PdfOcrPolicyTest {
    @Test
    fun sparseTextUsesOcrUntilExactlyEightyNonWhitespaceCharacters() {
        assertTrue(needsPdfTextRecognition(""))
        assertTrue(needsPdfTextRecognition("a".repeat(79)))
        assertFalse(needsPdfTextRecognition("a".repeat(80)))
        assertFalse(needsPdfTextRecognition("a".repeat(81)))
    }

    @Test
    fun whitespaceDoesNotPromoteASparsePageToEmbeddedText() {
        assertTrue(needsPdfTextRecognition(" \t\r\n".repeat(80)))
        assertTrue(needsPdfTextRecognition("a".repeat(79) + " \t\r\n".repeat(80)))
        assertFalse(needsPdfTextRecognition(("a \t\r\n").repeat(80)))
    }

    @Test
    fun ordinaryPageDimensionsKeepTheThreeTimesEnlargementCap() {
        assertEquals(3.0, pdfOcrRenderScale(612.0, 792.0))
        assertEquals(3.0, pdfOcrRenderScale(100.0, 200.0))
        assertEquals(3.0, pdfOcrRenderScale(1.0, 1.0))
    }

    @Test
    fun pixelBudgetLimitsRasterAreaBeforeEitherEdgeLimit() {
        assertEquals(2.0, pdfOcrRenderScale(2000.0, 1000.0))
        assertEquals(2.8284271247461903, pdfOcrRenderScale(1000.0, 1000.0), 1e-12)
        assertEquals(0.7071067811865476, pdfOcrRenderScale(4000.0, 4000.0), 1e-12)
    }

    @Test
    fun longThinPagesRespectTheEdgeLimitIndependentlyOfPixelArea() {
        assertEquals(1.0, pdfOcrRenderScale(4096.0, 1.0))
        assertEquals(0.5, pdfOcrRenderScale(8192.0, 1024.0))
        assertEquals(2.048, pdfOcrRenderScale(1.0, 2000.0))
    }

    @Test
    fun portraitAndLandscapeUseTheSameScaleWithoutDimensionRounding() {
        assertEquals(2.0, pdfOcrRenderScale(1000.0, 2000.0))
        assertEquals(0.5, pdfOcrRenderScale(1024.0, 8192.0))
        assertEquals(2.048, pdfOcrRenderScale(2000.0, 1.0))
    }
}
