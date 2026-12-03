package dev.orestegabo.portfolio.investments

import kotlin.math.sqrt

private const val MIN_EXTRACTED_TEXT_CHARACTERS = 80
private const val MAX_OCR_RENDER_SCALE = 3.0
private const val MAX_OCR_RENDER_PIXELS = 8_000_000.0
private const val MAX_OCR_RENDER_EDGE = 4096.0

/** Sparse embedded text falls back to local OCR; whitespace does not establish a readable page. */
internal fun needsPdfTextRecognition(text: String): Boolean =
    text.count { !it.isWhitespace() } < MIN_EXTRACTED_TEXT_CHARACTERS

/**
 * Shared OCR memory/resolution budget, separate from the smaller document-preview budget. Platform adapters validate
 * positive page dimensions and own final raster sizing/rounding.
 */
internal fun pdfOcrRenderScale(pageWidth: Double, pageHeight: Double): Double =
    minOf(
        MAX_OCR_RENDER_SCALE,
        sqrt(MAX_OCR_RENDER_PIXELS / (pageWidth * pageHeight)),
        MAX_OCR_RENDER_EDGE / pageWidth,
        MAX_OCR_RENDER_EDGE / pageHeight,
    )
