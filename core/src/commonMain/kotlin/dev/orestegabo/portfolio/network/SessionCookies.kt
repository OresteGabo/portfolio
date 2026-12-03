package dev.orestegabo.portfolio.network

import dev.orestegabo.portfolio.investments.JsonList
import dev.orestegabo.portfolio.investments.JsonRecord
import io.ktor.client.plugins.cookies.AcceptAllCookiesStorage
import io.ktor.client.plugins.cookies.CookiesStorage
import io.ktor.http.Cookie
import io.ktor.http.CookieEncoding
import io.ktor.http.Url
import io.ktor.util.date.GMTDate
import kotlin.time.Clock
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val MAX_SESSION_SNAPSHOT_CHARACTERS = 32_768
private const val MAX_RESTORED_COOKIES = 16
private const val MAX_COOKIE_VALUE_CHARACTERS = 8192
private const val MILLISECONDS_PER_SECOND = 1000L
private val restorableSessionNames = setOf("__Host-bonds_session", "bonds_session_v2")
private val cookieNamePattern = Regex("[A-Za-z0-9_!#$%&'*+.^`|~-]{1,128}")

/** Keeps the transport cookie jar and its origin-bound, restorable session representation together. */
internal class SessionCookies : CookiesStorage {
    private data class SavedCookie(val cookie: Cookie, val expiresAt: Long?) {
        fun toRecord(): JsonRecord =
            JsonRecord()
                .put("name", cookie.name)
                .put("value", cookie.value)
                .put("domain", cookie.domain)
                .put("path", cookie.path)
                .put("secure", cookie.secure)
                .put("httpOnly", cookie.httpOnly)
                .put("encoding", cookie.encoding.name)
                .put("expiresAt", expiresAt)
    }

    private val mutex = Mutex()
    private var delegate = AcceptAllCookiesStorage()
    private val saved = mutableMapOf<String, SavedCookie>()

    override suspend fun get(requestUrl: Url): List<Cookie> = mutex.withLock {
        delegate.get(requestUrl)
    }

    override suspend fun addCookie(requestUrl: Url, cookie: Cookie) = mutex.withLock {
        delegate.addCookie(requestUrl, cookie)
        val expiresAt =
            cookie.maxAge?.let {
                Clock.System.now().toEpochMilliseconds() + it.toLong() * MILLISECONDS_PER_SECOND
            } ?: cookie.expires?.timestamp
        val normalized =
            cookie.copy(
                domain = cookie.domain ?: requestUrl.host,
                path = cookie.path ?: "/",
            )
        saved["${normalized.name}|${normalized.domain}|${normalized.path}"] = SavedCookie(normalized, expiresAt)
    }

    suspend fun snapshot(origin: String): String = mutex.withLock {
        val now = Clock.System.now().toEpochMilliseconds()
        val cookies =
            saved.values
                .filter { entry ->
                    entry.cookie.name in restorableSessionNames && (entry.expiresAt == null || entry.expiresAt > now)
                }
                .map { it.toRecord() }
        JsonRecord().put("origin", origin).put("cookies", JsonList(cookies)).toString()
    }

    suspend fun restore(origin: String, snapshot: String) {
        require(snapshot.length <= MAX_SESSION_SNAPSHOT_CHARACTERS) { "Saved session is invalid." }
        val record = JsonRecord(snapshot)
        require(record.text("origin") == origin) { "Saved session belongs to another server." }
        val url = Url(origin)
        val now = Clock.System.now().toEpochMilliseconds()
        val rows = record.rows("cookies")
        require(rows.size <= MAX_RESTORED_COOKIES) { "Saved session is invalid." }
        val restored = rows.mapNotNull { row ->
            val expiresAt = row.text("expiresAt").toLongOrNull()
            // Preserve legacy admission order: expired rows are skipped before checking other fields.
            if (expiresAt != null && expiresAt <= now) return@mapNotNull null
            val domain = row.text("domain")
            val path = row.text("path")
            require(domain == url.host && path.startsWith('/') && !path.contains("..")) {
                "Saved session is invalid."
            }
            val name = row.text("name")
            val value = row.text("value")
            require(
                cookieNamePattern.matches(name) &&
                    value.length <= MAX_COOKIE_VALUE_CHARACTERS &&
                    value.none { it == '\r' || it == '\n' || it == ';' },
            ) {
                "Saved session is invalid."
            }
            Cookie(
                name,
                value,
                CookieEncoding.valueOf(row.text("encoding")),
                expires = expiresAt?.let(::GMTDate),
                domain = url.host,
                path = path,
                secure = row.optBoolean("secure"),
                httpOnly = row.optBoolean("httpOnly"),
            )
        }
        // Validate every surviving row before clearing. Replacement retains the existing per-cookie locks.
        clear()
        restored.forEach { addCookie(url, it) }
    }

    suspend fun clear() = mutex.withLock {
        delegate.close()
        delegate = AcceptAllCookiesStorage()
        saved.clear()
    }

    override fun close() {
        delegate.close()
    }
}
