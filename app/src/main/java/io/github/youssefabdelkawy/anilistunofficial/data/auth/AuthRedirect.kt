package io.github.youssefabdelkawy.anilistunofficial.data.auth

import java.net.URLDecoder

/** What AniList sent back to `anilistunofficial://auth` after the login page. */
sealed interface AuthRedirect {
    data class Success(val accessToken: String, val expiresInSeconds: Long?) : AuthRedirect

    data class Failure(val message: String) : AuthRedirect
}

/**
 * Reads AniList's redirect. On success the token is in the fragment:
 * `anilistunofficial://auth#access_token=abc&token_type=Bearer&expires_in=31536000`.
 * If the user says no, AniList sends `?error=access_denied` instead.
 */
fun parseAuthRedirect(url: String): AuthRedirect {
    val fragment = url.substringAfter('#', "")
    val query = url.substringBefore('#').substringAfter('?', "")
    val params = parseParams(query) + parseParams(fragment)

    val token = params["access_token"]
    if (!token.isNullOrBlank()) {
        return AuthRedirect.Success(token, params["expires_in"]?.toLongOrNull())
    }
    return AuthRedirect.Failure(
        when (params["error"]) {
            null -> "AniList didn't send a login token. Try again."
            "access_denied" -> "Login was cancelled."
            else -> params["error_description"] ?: "AniList login failed. Try again."
        }
    )
}

private fun parseParams(text: String): Map<String, String> = text
    .split('&')
    .filter { '=' in it }
    .associate { decode(it.substringBefore('=')) to decode(it.substringAfter('=')) }

private fun decode(text: String): String = URLDecoder.decode(text, "UTF-8")
