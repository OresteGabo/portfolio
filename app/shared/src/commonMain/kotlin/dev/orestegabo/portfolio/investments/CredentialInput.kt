package dev.orestegabo.portfolio.investments

import androidx.compose.ui.text.input.PlatformImeOptions
import dev.orestegabo.portfolio.network.DEFAULT_ORIGIN
import dev.orestegabo.portfolio.network.LEGACY_WEBSITE_API_ORIGIN

enum class CredentialInput {
    USERNAME,
    PASSWORD,
    NEW_PASSWORD,
}

/** Semantics drive Android AutoFill; iOS additionally needs explicit UIKit input traits. */
expect fun credentialImeOptions(input: CredentialInput): PlatformImeOptions?

// Optional OS password-manager association only; this does not route API requests through a website.
// Never share credentials from test/custom servers with the production website's password entry.
internal fun passwordSharingDomain(origin: String): String? =
    if (origin == DEFAULT_ORIGIN || origin == LEGACY_WEBSITE_API_ORIGIN) "bonds.orestegabo.dev" else null
