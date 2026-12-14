package io.github.youssefabdelkawy.anilistunofficial.data.auth

/**
 * An AniList access token and when it stops working.
 * AniList tokens last one year and can't be refreshed, so after that the user logs in again.
 * [expiresAtEpochSeconds] is 0 when AniList didn't say.
 */
data class SavedToken(val accessToken: String, val expiresAtEpochSeconds: Long) {
    fun isExpired(nowEpochSeconds: Long): Boolean = expiresAtEpochSeconds in 1..nowEpochSeconds
}
