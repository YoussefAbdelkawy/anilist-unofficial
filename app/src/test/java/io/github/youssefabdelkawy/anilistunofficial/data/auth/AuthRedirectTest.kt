package io.github.youssefabdelkawy.anilistunofficial.data.auth

import io.github.youssefabdelkawy.anilistunofficial.data.AniList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthRedirectTest {
    @Test
    fun tokenInFragment() = assertEquals(
        AuthRedirect.Success("abc.def-123", 31_536_000),
        parseAuthRedirect("anilistunofficial://auth#access_token=abc.def-123&token_type=Bearer&expires_in=31536000")
    )

    @Test
    fun tokenWithoutExpiry() = assertEquals(
        AuthRedirect.Success("abc", null),
        parseAuthRedirect("anilistunofficial://auth#access_token=abc&token_type=Bearer")
    )

    @Test
    fun encodedCharactersAreDecoded() = assertEquals(
        AuthRedirect.Success("a+b/c=", null),
        parseAuthRedirect("anilistunofficial://auth#access_token=a%2Bb%2Fc%3D")
    )

    @Test
    fun userCancelled() = assertEquals(
        AuthRedirect.Failure("Login was cancelled."),
        parseAuthRedirect("anilistunofficial://auth?error=access_denied&error_description=The+user+denied")
    )

    @Test
    fun otherErrorShowsAniListsDescription() = assertEquals(
        AuthRedirect.Failure("Client authentication failed"),
        parseAuthRedirect(
            "anilistunofficial://auth?error=invalid_client&error_description=Client+authentication+failed"
        )
    )

    @Test
    fun noTokenAndNoError() = assertEquals(
        AuthRedirect.Failure("AniList didn't send a login token. Try again."),
        parseAuthRedirect("anilistunofficial://auth")
    )

    @Test
    fun emptyToken() = assertTrue(parseAuthRedirect("anilistunofficial://auth#access_token=") is AuthRedirect.Failure)

    @Test
    fun loginUrlUsesImplicitGrant() = assertEquals(
        "https://anilist.co/api/v2/oauth/authorize?client_id=12345&response_type=token",
        AniList.loginUrl("12345")
    )

    @Test
    fun tokenExpiry() {
        val token = SavedToken("abc", expiresAtEpochSeconds = 1_000)
        assertFalse(token.isExpired(999))
        assertTrue(token.isExpired(1_000))
        assertFalse(SavedToken("abc", expiresAtEpochSeconds = 0).isExpired(5_000))
    }
}
