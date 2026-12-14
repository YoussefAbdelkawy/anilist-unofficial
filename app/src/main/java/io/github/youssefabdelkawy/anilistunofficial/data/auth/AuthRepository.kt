package io.github.youssefabdelkawy.anilistunofficial.data.auth

import io.github.youssefabdelkawy.anilistunofficial.data.AniList
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Whether the user is logged in. [token] is null when logged out; [message] explains why
 * the login screen is showing (login cancelled, login expired...).
 */
data class AuthState(val token: String? = null, val message: String? = null) {
    val isLoggedIn: Boolean get() = token != null
}

/** Logs in with AniList (implicit grant), remembers the token and logs out. */
@Singleton
class AuthRepository @Inject constructor(private val tokenStore: TokenStore) {
    private val _state = MutableStateFlow(loadSavedState())
    val state: StateFlow<AuthState> = _state.asStateFlow()

    /** The token to send with API requests, or null when logged out. */
    val accessToken: String? get() = _state.value.token

    /** AniList's login page, or null when no client ID is set in local.properties. */
    fun loginUrl(): String? = AniList.clientId.takeIf { it.isNotBlank() }?.let(AniList::loginUrl)

    /** Handles `anilistunofficial://auth...` after the user approves or cancels on AniList. */
    fun handleRedirect(url: String) {
        when (val redirect = parseAuthRedirect(url)) {
            is AuthRedirect.Success -> {
                val expiresAt = redirect.expiresInSeconds?.let { nowEpochSeconds() + it } ?: 0L
                tokenStore.save(SavedToken(redirect.accessToken, expiresAt))
                _state.value = AuthState(token = redirect.accessToken)
            }
            is AuthRedirect.Failure -> {
                // A stray redirect must not log out someone who is already logged in.
                if (!_state.value.isLoggedIn) _state.value = AuthState(message = redirect.message)
            }
        }
    }

    fun logOut() {
        tokenStore.clear()
        _state.value = AuthState()
    }

    /** Called when AniList rejects [token]: it expired or the user revoked it on the website. */
    fun onTokenRejected(token: String) {
        if (_state.value.token != token) return
        tokenStore.clear()
        _state.value = AuthState(message = EXPIRED_MESSAGE)
    }

    private fun loadSavedState(): AuthState {
        val saved = tokenStore.load() ?: return AuthState()
        if (saved.isExpired(nowEpochSeconds())) {
            tokenStore.clear()
            return AuthState(message = EXPIRED_MESSAGE)
        }
        return AuthState(token = saved.accessToken)
    }

    private fun nowEpochSeconds(): Long = System.currentTimeMillis() / 1000

    private companion object {
        const val EXPIRED_MESSAGE = "Your AniList login has expired. Log in again to keep your list up to date."
    }
}
