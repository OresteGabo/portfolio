@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package dev.orestegabo.portfolio.investments

import androidx.lifecycle.ViewModelStore
import dev.orestegabo.portfolio.network.PortfolioApi
import io.ktor.client.engine.mock.*
import io.ktor.http.*
import io.ktor.http.content.OutgoingContent
import kotlin.io.encoding.Base64
import kotlin.test.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.*

class BondApplicationUploadTest {
    private fun issue() =
        JsonRecord().put("id", "2026-11-5y-new").put("title", "New 5-year bond").put("closingBookDate", "2026-11-11")

    private fun savedForm() =
        JsonRecord()
            .put("id", "one-shared-form")
            .put("category", BOND_APPLICATION_CATEGORY)
            .put("bidTerms", JsonRecord().put("settlementDate", "2026-12-18"))

    private fun TestScope.model(
        owner: Boolean,
        uploads: MutableList<JsonRecord>,
        documents: () -> List<JsonRecord> = { emptyList() },
        writes: MutableList<String> = mutableListOf(),
        refresh: () -> Pair<JsonRecord, HttpStatusCode> = { error("No refresh expected") },
    ): PortfolioModel {
        val settings =
            object : ServerSettings {
                override fun readOrigin() = "https://forms.example.test"

                override fun writeOrigin(origin: String) {}
            }
        return PortfolioModel(
            settings,
            assets = { "[]".encodeToByteArray() },
            apiFactory = { origin ->
                PortfolioApi(
                    origin,
                    MockEngine(
                        MockEngineConfig().apply {
                            dispatcher = StandardTestDispatcher(testScheduler)
                            addHandler { request ->
                                val path = request.url.encodedPath
                                if (request.method != HttpMethod.Get) writes += "${request.method.value} $path"
                                if (path == "/api/bonds/application-forms/one-shared-form/refresh") {
                                    assertEquals(HttpMethod.Post, request.method)
                                    assertTrue(
                                        request.body is OutgoingContent.NoContent,
                                        "Refresh must not upload PDF bytes or client terms",
                                    )
                                    val (body, status) = refresh()
                                    return@addHandler respond(
                                        body.toString(),
                                        status = status,
                                        headers =
                                            headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                                    )
                                }
                                assertFalse(
                                    path.startsWith("/api/bonds/documents/"),
                                    "Refresh must not download or reupload the PDF",
                                )
                                val body =
                                    when (path) {
                                        "/api/bonds/auth/session" ->
                                            """{"authenticated":true,"user":{"id":"test-account","isOwner":$owner,"canPublishPublicData":true}}"""
                                        "/api/bonds/documents" ->
                                            if (request.method == HttpMethod.Post) {
                                                uploads +=
                                                    JsonRecord(
                                                        (request.body as OutgoingContent.ByteArrayContent)
                                                            .bytes()
                                                            .decodeToString(),
                                                    )
                                                """{"documentId":"one-shared-form"}"""
                                            } else JsonRecord().put("documents", JsonList(documents())).toString()
                                        "/api/bonds/application-forms" ->
                                            JsonRecord()
                                                .put(
                                                    "forms",
                                                    JsonList(
                                                        documents().ifEmpty {
                                                            listOf(
                                                                JsonRecord()
                                                                    .put("id", "one-shared-form")
                                                                    .put("category", BOND_APPLICATION_CATEGORY),
                                                            )
                                                        },
                                                    ),
                                                )
                                                .toString()
                                        else -> "{}"
                                    }
                                respond(
                                    body,
                                    headers =
                                        headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                                )
                            }
                        },
                    ),
                )
            },
        )
    }

    @Test
    fun staffCannotPublishAnApplicationEvenWhenTheyCanPublishOtherSharedData() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val uploads = mutableListOf<JsonRecord>()
        val store = ViewModelStore()
        val model = model(false, uploads).also { store.put("forms", it) }
        try {
            advanceUntilIdle()
            assertNotNull(model.user)
            assertTrue(model.canPublishPublicData)
            model.publishBondApplicationForm(issue(), "%PDF-1.7\nblank\n%%EOF".encodeToByteArray()) {
                fail("Non-owner publication must fail")
            }
            advanceUntilIdle()
            assertTrue(uploads.isEmpty())
            assertEquals("Only the owner can upload bond application forms.", model.error)
        } finally {
            store.clear()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun ownerUsesSharedCategoryAndChunkProtocolWithoutCreatingAPurchase() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val uploads = mutableListOf<JsonRecord>()
        val store = ViewModelStore()
        val model = model(true, uploads).also { store.put("forms", it) }
        try {
            advanceUntilIdle()
            var completed = false
            val pdf = "%PDF-1.7\nblank public application\n%%EOF".encodeToByteArray()
            model.publishBondApplicationForm(issue(), pdf) { completed = true }
            advanceUntilIdle()
            assertTrue(completed)
            assertNull(model.error)
            val upload = uploads.single()
            assertEquals("Bond application", upload.getJSONObject("metadata").text("category"))
            assertEquals("shared", upload.getJSONObject("metadata").text("visibility"))
            assertEquals("2026-11-5y-new", upload.getJSONObject("metadata").text("calendarId"))
            assertContentEquals(pdf, Base64.decode(upload.text("content")))
            assertEquals("one-shared-form", model.documents.single().text("id"))
            assertTrue(model.portfolio.purchases.isEmpty())
        } finally {
            store.clear()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun nonOwnerCannotRefreshEvenWithSharedPublicationPermission() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val uploads = mutableListOf<JsonRecord>()
        val writes = mutableListOf<String>()
        val original = savedForm()
        val store = ViewModelStore()
        val model =
            model(false, uploads, documents = { listOf(original) }, writes = writes).also { store.put("forms", it) }
        try {
            advanceUntilIdle()
            writes.clear()
            assertTrue(model.canPublishPublicData)
            model.refreshBondApplicationForm(original)
            advanceUntilIdle()
            assertEquals("Only the owner can refresh application form data.", model.error)
            assertTrue(writes.isEmpty())
            assertTrue(uploads.isEmpty())
            assertEquals(original.toString(), model.documents.single().toString())
        } finally {
            store.clear()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun ownerRefreshReusesDocumentAndUpdatesTermsWithoutUploadingOrCreatingAnInvestment() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val uploads = mutableListOf<JsonRecord>()
        val writes = mutableListOf<String>()
        val original = savedForm()
        var stored = original
        val enriched =
            JsonRecord(original.toString())
                .put(
                    "bidTerms",
                    JsonRecord(original.getJSONObject("bidTerms").toString()).put("accruedInterestPer100", 4.865),
                )
        val store = ViewModelStore()
        val model =
            model(
                    true,
                    uploads,
                    documents = { listOf(stored) },
                    writes = writes,
                    refresh = {
                        stored = enriched
                        JsonRecord().put("form", enriched) to HttpStatusCode.OK
                    },
                )
                .also { store.put("forms", it) }
        try {
            advanceUntilIdle()
            writes.clear()
            model.refreshBondApplicationForm(original)
            advanceUntilIdle()
            assertNull(model.error)
            assertEquals(listOf("POST /api/bonds/application-forms/one-shared-form/refresh"), writes)
            assertTrue(uploads.isEmpty())
            assertTrue(model.portfolio.purchases.isEmpty())
            assertEquals("one-shared-form", model.documents.single().text("id"))
            assertEquals(4.865, model.documents.single().getJSONObject("bidTerms").getDouble("accruedInterestPer100"))
            assertEquals("Form data refreshed.", model.message)
        } finally {
            store.clear()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun invalidRefreshResponseCannotReplaceSavedForm() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            for (response in
                listOf(
                    JsonRecord(),
                    JsonRecord().put("form", savedForm().put("id", "wrong-form")),
                    JsonRecord().put("form", savedForm().put("category", "Bond confirmation")),
                )) {
                val original = savedForm()
                val uploads = mutableListOf<JsonRecord>()
                val store = ViewModelStore()
                val model =
                    model(
                            true,
                            uploads,
                            documents = { listOf(original) },
                            refresh = {
                                response to HttpStatusCode.OK
                            },
                        )
                        .also { store.put("forms", it) }
                try {
                    advanceUntilIdle()
                    model.refreshBondApplicationForm(original)
                    advanceUntilIdle()
                    assertEquals("The refreshed form could not be verified. Try again.", model.error)
                    assertEquals(original.toString(), model.documents.single().toString())
                    assertTrue(uploads.isEmpty())
                } finally {
                    store.clear()
                }
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun failedRefreshKeepsSavedTermsAndCanBeRetried() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val original = savedForm()
        var stored = original
        var attempts = 0
        val uploads = mutableListOf<JsonRecord>()
        val writes = mutableListOf<String>()
        val store = ViewModelStore()
        val model =
            model(
                    true,
                    uploads,
                    documents = { listOf(stored) },
                    writes = writes,
                    refresh = {
                        attempts++
                        if (attempts == 1)
                            JsonRecord().put("error", "Synthetic unavailable") to HttpStatusCode.ServiceUnavailable
                        else {
                            stored =
                                JsonRecord(original.toString())
                                    .put(
                                        "bidTerms",
                                        JsonRecord()
                                            .put("settlementDate", "2026-12-18")
                                            .put("accruedInterestPer100", 4.865),
                                    )
                            JsonRecord().put("form", stored) to HttpStatusCode.OK
                        }
                    },
                )
                .also { store.put("forms", it) }
        try {
            advanceUntilIdle()
            writes.clear()
            model.refreshBondApplicationForm(original)
            advanceUntilIdle()
            assertNotNull(model.error)
            assertEquals(original.toString(), model.documents.single().toString())
            model.refreshBondApplicationForm(original)
            advanceUntilIdle()
            assertNull(model.error)
            assertEquals(2, attempts)
            assertEquals(4.865, model.documents.single().getJSONObject("bidTerms").getDouble("accruedInterestPer100"))
            assertEquals(2, writes.size)
            assertTrue(uploads.isEmpty())
            assertTrue(model.portfolio.purchases.isEmpty())
        } finally {
            store.clear()
            Dispatchers.resetMain()
        }
    }
}
