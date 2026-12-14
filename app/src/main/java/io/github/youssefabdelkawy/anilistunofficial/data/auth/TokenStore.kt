package io.github.youssefabdelkawy.anilistunofficial.data.auth

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Keeps the AniList access token on the device, encrypted with a key from the Android Keystore. */
@Singleton
class TokenStore @Inject constructor(@ApplicationContext context: Context) {
    private val prefs: SharedPreferences = openEncryptedPrefs(context)

    fun load(): SavedToken? {
        val token = prefs.getString(KEY_TOKEN, null) ?: return null
        return SavedToken(token, prefs.getLong(KEY_EXPIRES_AT, 0L))
    }

    fun save(token: SavedToken) {
        prefs.edit {
            putString(KEY_TOKEN, token.accessToken)
            putLong(KEY_EXPIRES_AT, token.expiresAtEpochSeconds)
        }
    }

    fun clear() {
        prefs.edit { clear() }
    }

    private companion object {
        const val FILE_NAME = "anilist_auth"
        const val KEY_TOKEN = "access_token"
        const val KEY_EXPIRES_AT = "expires_at"
    }

    /**
     * security-crypto 1.1.0 marks these classes deprecated but has no replacement yet.
     * If the saved file can't be decrypted (for example the Keystore key was lost), it is
     * deleted and the user simply logs in again.
     */
    @Suppress("DEPRECATION")
    private fun openEncryptedPrefs(context: Context): SharedPreferences {
        fun open(): SharedPreferences {
            val masterKey = MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
            return EncryptedSharedPreferences.create(
                context,
                FILE_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }
        return try {
            open()
        } catch (e: Exception) {
            context.deleteSharedPreferences(FILE_NAME)
            open()
        }
    }
}
