package dev.orestegabo.portfolio.network

import dev.orestegabo.portfolio.investments.JsonRecord
import dev.orestegabo.portfolio.investments.UnlockPerformance
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.cookies.HttpCookies
import io.ktor.client.request.header
import io.ktor.client.request.prepareRequest
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.URLProtocol
import io.ktor.http.Url
import io.ktor.http.contentLength
import io.ktor.http.contentType
import io.ktor.http.decodeURLPart
import io.ktor.utils.io.cancel
import io.ktor.utils.io.readAvailable
import kotlin.random.Random
import kotlinx.coroutines.CancellationException

private const val CONNECT_TIMEOUT_MILLIS = 15_000L
private const val REQUEST_TIMEOUT_MILLIS = 45_000L
private const val SOCKET_TIMEOUT_MILLIS = 40_000L
private const val MAX_PRIVATE_RESPONSE_BYTES = 24 * 1024 * 1024
private const val RESPONSE_BUFFER_BYTES = 8192
private const val REQUEST_ID_BYTES = 16

class ApiException(val status: Int, message: String) : Exception(message)

internal expect fun createPlatformHttpEngine(): HttpClientEngine

expect val allowsDevelopmentHttp: Boolean

/** Shared transport policy. Session snapshots are only persisted by the native authenticated vault. */
class PortfolioApi(
    override val origin: String,
    engine: HttpClientEngine = createPlatformHttpEngine(),
    allowHttp: Boolean = allowsDevelopmentHttp,
) : PortfolioSessionApi {
    private val cookies = SessionCookies()
    private val client: HttpClient

    init {
        val url = runCatching { Url(origin) }.getOrElse { error("Enter a valid server origin.") }
        require(url.protocol == URLProtocol.HTTPS || (allowHttp && url.protocol == URLProtocol.HTTP)) {
            "Use an HTTPS server URL. HTTP is available in debug builds only."
        }
        require(
            url.host.isNotBlank() &&
                url.user == null &&
                url.password == null &&
                url.parameters.isEmpty() &&
                url.fragment.isEmpty() &&
                url.encodedPath.trim('/').isEmpty(),
        ) {
            "Enter the server origin only, for example $DEFAULT_ORIGIN"
        }
        client =
            HttpClient(engine) {
                expectSuccess = false
                followRedirects = false
                install(HttpCookies) { storage = cookies }
                install(HttpTimeout) {
                    connectTimeoutMillis = CONNECT_TIMEOUT_MILLIS
                    requestTimeoutMillis = REQUEST_TIMEOUT_MILLIS
                    socketTimeoutMillis = SOCKET_TIMEOUT_MILLIS
                }
            }
    }

    override suspend fun request(path: String, method: String, body: JsonRecord?): JsonRecord {
        val raw = bytes(path, method, body)
        return UnlockPerformance.measure("json_decode") {
            val text = raw.decodeToString()
            if (text.isBlank()) {
                JsonRecord()
            } else {
                try {
                    JsonRecord(text)
                } catch (failure: IllegalArgumentException) {
                    throw ApiResponseException(failure)
                }
            }
        }
    }

    override suspend fun bytes(path: String, method: String, body: JsonRecord?): ByteArray {
        validateApiPath(path)
        val requestId =
            if (UnlockPerformance.enabled) {
                Random.nextBytes(REQUEST_ID_BYTES).joinToString("") {
                    (it.toInt() and 255).toString(16).padStart(2, '0')
                }
            } else {
                ""
            }
        val timing = UnlockPerformance.begin("http_$method", requestId, UnlockPerformance.route(path))
        var outcome = "failed"
        try {
            return client
                .prepareRequest(origin + path) {
                    if (requestId.isNotEmpty()) header("X-Request-ID", requestId)
                    this.method = HttpMethod.parse(method)
                    header(HttpHeaders.Accept, "application/json, application/pdf")
                    header(HttpHeaders.Origin, origin)
                    if (body != null) {
                        contentType(ContentType.Application.Json)
                        setBody(UnlockPerformance.measureSync("json_encode") { body.toString() })
                    }
                }
                .execute { response ->
                    outcome = response.status.value.toString()
                    val bytes = response.readBoundedBytes()
                    if (response.status.value !in 200..299) {
                        val message = runCatching { JsonRecord(bytes.decodeToString()).text("error") }.getOrNull()
                        throw ApiException(
                            response.status.value,
                            message?.takeIf { it.isNotBlank() }
                                ?: "Server returned HTTP ${response.status.value}. Please try again.",
                        )
                    }
                    bytes
                }
        } catch (failure: Throwable) {
            throw when (failure) {
                is CancellationException -> {
                    outcome = "cancelled"
                    failure
                }
                is HttpRequestTimeoutException,
                is ConnectTimeoutException,
                is SocketTimeoutException -> {
                    outcome = "timeout"
                    ApiTimeoutException(failure)
                }
                is ApiException -> {
                    outcome = failure.status.toString()
                    failure
                }
                else -> {
                    outcome = "failed"
                    failure
                }
            }
        } finally {
            timing?.end(outcome)
        }
    }

    override suspend fun hasSession(): Boolean = JsonRecord(sessionSnapshot()).rows("cookies").isNotEmpty()

    override suspend fun sessionSnapshot(): String = cookies.snapshot(origin)

    override suspend fun restoreSession(snapshot: String) = cookies.restore(origin, snapshot)

    override suspend fun clearSession() = cookies.clear()

    override fun close() = client.close()
}

private fun validateApiPath(path: String) {
    val decoded = path.substringBefore('?').decodeURLPart()
    require(
        path.startsWith("/api/bonds/") &&
            !decoded.contains("..") &&
            !path.contains('\\') &&
            !path.contains('#') &&
            !path.contains('\r') &&
            !path.contains('\n'),
    ) {
        "Invalid API path."
    }
}

/** Bound the streamed body even when Content-Length is absent or inaccurate. */
private suspend fun HttpResponse.readBoundedBytes(): ByteArray {
    require((contentLength() ?: 0) <= MAX_PRIVATE_RESPONSE_BYTES) { "Response is too large." }
    val chunks = mutableListOf<ByteArray>()
    var total = 0
    val channel = bodyAsChannel()
    val buffer = ByteArray(RESPONSE_BUFFER_BYTES)
    try {
        while (true) {
            val count = channel.readAvailable(buffer)
            if (count < 0) break
            if (count == 0) continue
            total += count
            require(total <= MAX_PRIVATE_RESPONSE_BYTES) { "Response is too large." }
            chunks += buffer.copyOf(count)
        }
    } finally {
        channel.cancel()
    }
    val bytes = ByteArray(total)
    var offset = 0
    for (chunk in chunks) {
        chunk.copyInto(bytes, offset)
        offset += chunk.size
    }
    return bytes
}

/** Default transport composition; callers own and close the returned session. */
fun createPortfolioSession(origin: String): PortfolioSessionApi = PortfolioApi(origin)
