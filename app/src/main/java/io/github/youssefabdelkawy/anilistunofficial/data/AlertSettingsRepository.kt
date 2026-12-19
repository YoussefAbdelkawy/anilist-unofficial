package io.github.youssefabdelkawy.anilistunofficial.data

import io.github.youssefabdelkawy.anilistunofficial.data.local.EpisodeAlertDao
import io.github.youssefabdelkawy.anilistunofficial.data.local.toAlertSetting
import io.github.youssefabdelkawy.anilistunofficial.data.local.toEntity
import io.github.youssefabdelkawy.anilistunofficial.domain.AlertSetting
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The alert mode the user picked for each show, and the default for shows added later. They're kept
 * on the phone only, not on AniList.
 */
@Singleton
class AlertSettingsRepository @Inject constructor(
    private val dao: EpisodeAlertDao,
    private val defaults: DefaultAlertStore
) {
    /** The settings by media id. A show without one (not yet given the default) uses [defaultSetting]. */
    val settings: Flow<Map<Int, AlertSetting>> =
        dao.observeSettings().map { rows -> rows.associate { it.mediaId to it.toAlertSetting() } }

    val defaultSetting: Flow<AlertSetting> = defaults.setting

    suspend fun save(mediaId: Int, setting: AlertSetting) = dao.saveSetting(setting.toEntity(mediaId))

    /** Changes the default. Shows already on the Watching list keep their mode. */
    suspend fun saveDefault(setting: AlertSetting) = defaults.set(setting)

    /**
     * Gives the default mode to the shows in [mediaIds] that don't have one yet, so changing the default
     * later only affects shows added after that.
     */
    suspend fun assignDefault(mediaIds: List<Int>) {
        if (mediaIds.isEmpty()) return
        val default = defaults.get()
        dao.insertSettingsIfMissing(mediaIds.map { default.toEntity(it) })
    }
}
