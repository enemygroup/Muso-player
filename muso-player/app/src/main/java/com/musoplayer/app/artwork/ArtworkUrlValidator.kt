package com.musoplayer.app.artwork

import java.net.URI

sealed interface UrlValidation {
    data class Valid(val url: String) : UrlValidation
    data class Invalid(val reason: String) : UrlValidation
}

/**
 * Checks a user-entered artwork link before it is saved.
 * Only http and https are accepted. Image content is checked later, when the image loads;
 * a link that loads nothing falls back to the default artwork.
 */
object ArtworkUrlValidator {

    private const val MAX_LENGTH = 2048

    fun validate(raw: String): UrlValidation {
        val candidate = raw.trim()
        if (candidate.isEmpty()) return UrlValidation.Invalid("Enter an image link")
        if (candidate.length > MAX_LENGTH) return UrlValidation.Invalid("That link is too long")

        val uri = try {
            URI(candidate)
        } catch (e: Exception) {
            return UrlValidation.Invalid("That is not a valid link")
        }

        val scheme = uri.scheme?.lowercase()
        if (scheme != "https" && scheme != "http") {
            return UrlValidation.Invalid("Only http and https links are supported")
        }
        if (uri.host.isNullOrBlank()) {
            return UrlValidation.Invalid("That link has no website address")
        }
        return UrlValidation.Valid(uri.toString())
    }
}
