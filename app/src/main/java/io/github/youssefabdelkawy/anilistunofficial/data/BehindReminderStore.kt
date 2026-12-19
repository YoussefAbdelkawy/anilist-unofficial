package io.github.youssefabdelkawy.anilistunofficial.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.youssefabdelkawy.anilistunofficial.domain.BehindSetting
import io.github.youssefabdelkawy.anilistunofficial.domain.DEFAULT_BEHIND_THRESHOLD
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** The "you're behind" reminder setting. Off until the user turns it on. */
@Singleton
class BehindReminderStore @Inject constructor(@ApplicationContext private val context: Context) {
    val setting: Flow<BehindSetting> =
        context.settingsStore.data.map { prefs ->
            BehindSetting(
                enabled = prefs[KEY_ENABLED] ?: false,
                threshold = prefs[KEY_THRESHOLD] ?: DEFAULT_BEHIND_THRESHOLD
            )
        }

    suspend fun get(): BehindSetting = setting.first()

    suspend fun set(setting: BehindSetting) {
        context.settingsStore.edit { prefs ->
            prefs[KEY_ENABLED] = setting.enabled
            prefs[KEY_THRESHOLD] = setting.threshold
        }
    }

    private companion object {
        val KEY_ENABLED = booleanPreferencesKey("behind_reminder_enabled")
        val KEY_THRESHOLD = intPreferencesKey("behind_reminder_threshold")
    }
}
