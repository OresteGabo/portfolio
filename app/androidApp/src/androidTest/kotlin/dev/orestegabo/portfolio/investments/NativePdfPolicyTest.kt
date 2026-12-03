package dev.orestegabo.portfolio.investments

import androidx.test.platform.app.InstrumentationRegistry
import kotlin.math.abs
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

/** Synthetic PDFs only. Exercises the real replacement reader and its structure policy. */
class NativePdfPolicyTest {
    private fun equivalent(expected: JsonElement, actual: JsonElement, path: String) {
        when {
            expected is JsonObject && actual is JsonObject -> {
                assertEquals(path, expected.keys, actual.keys)
                expected.forEach { (key, value) -> equivalent(value, actual.getValue(key), "$path.$key") }
            }
            expected is JsonArray && actual is JsonArray -> {
                assertEquals(path, expected.size, actual.size)
                expected.forEachIndexed { i, value -> equivalent(value, actual[i], "$path[$i]") }
            }
            expected is JsonPrimitive &&
                actual is JsonPrimitive &&
                !expected.isString &&
                !actual.isString &&
                expected.doubleOrNull != null &&
                actual.doubleOrNull != null -> assertTrue(path, abs(expected.double - actual.double) < 1e-8)
            else -> assertEquals(path, expected, actual)
        }
    }

    private suspend fun withEngine(action: suspend (LocalInvestmentEngine) -> Unit) {
        val engine = LocalInvestmentEngine(InstrumentationRegistry.getInstrumentation().targetContext)
        try {
            action(engine)
        } finally {
            engine.destroy()
        }
    }

    @Test
    fun nativeReaderPreservesSignedDocumentsAndWrappedStatementRows(): Unit = runBlocking {
        val assets = InstrumentationRegistry.getInstrumentation().context.assets
        withEngine { engine ->
            for ((name, kind) in
                listOf(
                    "signed-issuance" to "bond-issuance",
                    "signed-equity" to "equity",
                    "signed-bond" to "bond",
                    "signed-statement" to "statement",
                    "positioned-statement" to "statement",
                )) {
                val bytes = assets.open("native-pdf/$name.pdf").use { it.readBytes() }
                val result = engine.run("pdf", pdf = bytes)
                assertEquals(name, kind, result.text("kind"))
                assertFalse(name, result.optBoolean("usedOcr"))
                val expected =
                    assets.open("native-pdf/$name.json").bufferedReader().use { Json.parseToJsonElement(it.readText()) }
                equivalent(expected, Json.parseToJsonElement(result.toString()), name)
                if (kind == "equity")
                    assertEquals(340728.5, result.getJSONObject("fields").optDouble("netAmountPayable"), .001)
                if (kind == "statement") {
                    assertEquals(name, 4, result.rows("rows").size)
                    assertEquals(
                        "10000000001#01",
                        result.rows("rows").first { it.text("kind") == "equity" }.text("contractNote"),
                    )
                }
            }
        }
    }

    @Test
    fun internalNavigationIsAcceptedButExternalAndChainedActionsAreRejected(): Unit = runBlocking {
        withEngine { engine ->
            val text =
                """TREASURY BOND APPLICATION FORM
T-Bond n°: FXD 2/2026/7yrs DATED 16/12/2026
Tenor: 7 years
Reopen date: 16/12/2026
Settlement Date (T+2): 18/12/2026
Redemption date: 08/07/2033"""
            for (action in listOf("/Dest [3 0 R /Fit]", "/A << /S /GoTo /D [3 0 R /Fit] >>")) {
                val result = engine.run("pdf", pdf = applicationFormFixturePdf(text, action))
                assertEquals("bond-application", result.text("kind"))
                assertFalse(result.getJSONObject("fields").has("faceValue"))
            }
            for (action in
                listOf(
                    "/A << /S /URI /URI (https://example.invalid) >>",
                    "/A << /S /GoTo /D [3 0 R /Fit] /Next << /S /JavaScript /JS (void\\(0\\)) >> >>",
                )) {
                assertTrue(
                    runCatching { engine.run("pdf", pdf = applicationFormFixturePdf(text, action)) }.exceptionOrNull()
                        is IllegalArgumentException,
                )
            }
        }
    }

    @Test
    fun nativeReaderRejectsActionsAndNonSignatureFieldsAndThenRecovers(): Unit = runBlocking {
        val assets = InstrumentationRegistry.getInstrumentation().context.assets
        withEngine { engine ->
            for (name in listOf("active-signature", "active-action", "text-widget")) {
                val bytes = assets.open("native-pdf/$name.pdf").use { it.readBytes() }
                assertTrue(
                    name,
                    runCatching { engine.run("pdf", pdf = bytes) }.exceptionOrNull() is IllegalArgumentException,
                )
            }
            assertEquals(
                "bond-issuance",
                engine
                    .run("pdf", pdf = assets.open("native-pdf/signed-issuance.pdf").use { it.readBytes() })
                    .text("kind"),
            )
        }
    }
}

/** Synthetic text PDF with a real internal annotation, exercising extraction rather than a parser stub. */
internal fun applicationFormFixturePdf(text: String, link: String = "/Dest [3 0 R /Fit]"): ByteArray {
    fun encoded(value: String) = value.toByteArray(Charsets.ISO_8859_1)
    val lines =
        text.lines().joinToString("\n") { line ->
            "(${line.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")}) Tj T*"
        }
    val content = "BT /F1 12 Tf 30 740 Td 18 TL\n$lines\nET"
    val objects =
        listOf(
            "<< /Type /Catalog /Pages 2 0 R >>",
            "<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
            "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Resources << /Font << /F1 5 0 R >> >> /Contents 4 0 R /Annots [6 0 R] >>",
            "<< /Length ${encoded(content).size} >>\nstream\n$content\nendstream",
            "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>",
            "<< /Type /Annot /Subtype /Link /Rect [10 10 40 30] $link >>",
        )
    val pdf = StringBuilder("%PDF-1.7\n")
    val offsets = objects.mapIndexed { index, value ->
        encoded(pdf.toString()).size.also { pdf.append("${index + 1} 0 obj\n$value\nendobj\n") }
    }
    val xref = encoded(pdf.toString()).size
    pdf.append("xref\n0 ${objects.size + 1}\n0000000000 65535 f \n")
    offsets.forEach { pdf.append(it.toString().padStart(10, '0')).append(" 00000 n \n") }
    pdf.append("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xref\n%%EOF")
    return encoded(pdf.toString())
}
