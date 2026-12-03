package dev.orestegabo.portfolio.investments

import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.test.core.app.ActivityScenario
import dev.orestegabo.portfolio.design.structCapitalColorScheme
import dev.orestegabo.portfolio.network.PortfolioApi
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Synthetic credentials and vault only; the dialog never invokes a device authentication prompt. */
class SettingsDialogLifecycleTest {
    @Test
    fun secureSignInDraftSurvivesRecompositionCancelClearsItAndLogoutCanBeCancelled() {
        val ui = UsabilityTestDriver()
        val origin = "https://settings-dialog.example.test"
        val settings =
            object : ServerSettings {
                override fun readOrigin() = origin

                override fun writeOrigin(origin: String) = Unit

                override fun readLanguage() = "en"

                override fun readScreenCaptureAllowed() = true
            }
        val submittedPasswords = CopyOnWriteArrayList<String>()
        val logoutCalls = AtomicInteger()
        val vaultWrites = AtomicInteger()
        var savedCredential: String? = null
        val vault =
            object : SecureSignIn {
                override val available = true
                override val unlockLabel = "Fingerprint"

                override fun hasSaved(origin: String) = savedCredential != null

                override suspend fun read(origin: String) = savedCredential

                override suspend fun save(origin: String, value: String): Boolean {
                    vaultWrites.incrementAndGet()
                    savedCredential = value
                    return true
                }

                override fun delete(origin: String) {
                    savedCredential = null
                }

                override fun lock() = Unit
            }
        val http = MockEngine { request ->
            val body =
                when {
                    request.url.encodedPath.endsWith("/auth/login") -> {
                        val payload =
                            JsonRecord((request.body as OutgoingContent.ByteArrayContent).bytes().decodeToString())
                        submittedPasswords.add(payload.text("password"))
                        """{"user":{"id":"settings-dialog","email":"settings@example.test"}}"""
                    }
                    request.url.encodedPath.endsWith("/auth/logout") -> {
                        logoutCalls.incrementAndGet()
                        "{}"
                    }
                    request.url.encodedPath.endsWith("/mobile-overview") ->
                        """{"version":1,"purchases":[],"holdings":[]}"""
                    else -> "{}"
                }
            respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }
        val api = PortfolioApi(origin, http)
        val actions =
            object : NativeActions {
                override suspend fun pickPdf(onSelected: () -> Unit): ByteArray? = null

                override suspend fun savePdf(fileName: String, bytes: ByteArray) = false

                override fun openUrl(url: String) = error("No external navigation in this fixture")

                override fun shareText(text: String) = error("No external sharing in this fixture")
            }
        val theme = mutableStateOf("light")
        val page = mutableStateOf("security")
        fun enabled(label: String): Boolean {
            var node = ui.await(label)
            while (!node.isClickable && node.parent != null) node = node.parent
            return node.isEnabled
        }
        try {
            UsabilityPreferences().use {
                ActivityScenario.launch(GuestExperienceHostActivity::class.java).use { scene ->
                    lateinit var model: PortfolioModel
                    scene.onActivity { host ->
                        model =
                            PortfolioModel(
                                settings,
                                assets = { "[]".encodeToByteArray() },
                                vault = vault,
                                apiFactory = { api },
                                deferAccountStartup = true,
                            )
                        host.viewModelStore.put("settings-dialog", model)
                        AppLanguage.initialize(settings)
                        model.login("settings@example.test", "synthetic-login-only")
                    }
                    ui.waitUntil("synthetic account ready") { model.user != null && !model.busy }
                    scene.onActivity { host ->
                        host.setContent {
                            CompositionLocalProvider(LocalNativeActions provides actions) {
                                MaterialTheme(colorScheme = structCapitalColorScheme(theme.value == "dark")) {
                                    SettingsScreen(
                                        model,
                                        theme.value,
                                        {},
                                        "area",
                                        {},
                                        {},
                                        {},
                                        {},
                                        page = page.value,
                                    )
                                }
                            }
                        }
                    }
                    ui.click("Secure sign-in")
                    ui.await("Enable secure sign-in")
                    assertFalse(enabled("Enable"))
                    val draft = "synthetic-dialog-draft"
                    ui.enter("Password", draft)
                    assertTrue(
                        "The credential field stays classified as a password",
                        ui.nodes().any { it.isEditable && it.isPassword },
                    )
                    // This is an ordinary screen recomposition, not a fresh composition or dialog.
                    scene.onActivity { theme.value = "dark" }
                    ui.await("Enable secure sign-in")
                    assertTrue(enabled("Enable"))
                    ui.click("Enable")
                    ui.waitUntil("secure sign-in acknowledged") { model.secureSignInEnabled && !model.busy }
                    assertEquals(listOf("synthetic-login-only", draft), submittedPasswords.toList())
                    assertEquals(1, vaultWrites.get())
                    assertNotNull(savedCredential)

                    ui.click("Secure sign-in")
                    ui.waitUntil("secure sign-in disabled") { !model.secureSignInEnabled && !model.busy }
                    ui.click("Secure sign-in")
                    ui.await("Enable secure sign-in")
                    assertFalse("A completed dialog cannot retain its previous password", enabled("Enable"))
                    ui.enter("Password", "synthetic-cancelled-draft")
                    ui.click("Cancel")
                    ui.click("Secure sign-in")
                    ui.await("Enable secure sign-in")
                    assertFalse("Cancel clears the password before the dialog reopens", enabled("Enable"))
                    assertTrue(ui.nodes().any { it.isEditable && it.isPassword })
                    ui.click("Cancel")

                    scene.onActivity { page.value = "account" }
                    ui.scroll("Sign out")
                    ui.click("Sign out")
                    ui.await("Sign out?")
                    ui.click("Cancel")
                    ui.await("Sign out")
                    assertEquals("settings-dialog", model.user?.text("id"))
                    assertEquals("Cancelling must not contact the logout endpoint", 0, logoutCalls.get())
                    assertEquals("Cancelled drafts must not be submitted", 2, submittedPasswords.size)
                    assertEquals(1, vaultWrites.get())
                }
            }
        } finally {
            http.close()
        }
    }
}
