package io.github.youssefabdelkawy.anilistunofficial.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.youssefabdelkawy.anilistunofficial.domain.AlertSetting
import io.github.youssefabdelkawy.anilistunofficial.domain.DEFAULT_EVERY_N
import io.github.youssefabdelkawy.anilistunofficial.domain.NotifyMode
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** The app's settings file, shared by the settings stores. */
internal val Context.settingsStore by preferencesDataStore(name = "settings")

/** The alert mode given to shows when they're first added to the Watching list. */
@Singleton
class DefaultAlertStore @Inject constructor(@ApplicationContext private val context: Context) {
    val setting: Flow<AlertSetting> =
        context.settingsStore.data.map { prefs ->
            AlertSetting(
                // A mode saved by a future version that this one doesn't know falls back to every episode.
                mode = NotifyMode.entries.firstOrNull { it.name == prefs[KEY_MODE] } ?: NotifyMode.EVERY_EPISODE,
                everyN = prefs[KEY_EVERY_N] ?: DEFAULT_EVERY_N
            )
        }

    suspend fun get(): AlertSetting = setting.first()

    suspend fun set(setting: AlertSetting) {
        context.settingsStore.edit { prefs ->
            prefs[KEY_MODE] = setting.mode.name
            prefs[KEY_EVERY_N] = setting.everyN
        }
    }

    private companion object {
        val KEY_MODE = stringPreferencesKey("default_alert_mode")
        val KEY_EVERY_N = intPreferencesKey("default_alert_every_n")
    }
}
