package io.github.youssefabdelkawy.anilistunofficial.data

import io.github.youssefabdelkawy.anilistunofficial.data.local.EpisodeAlertDao
import io.github.youssefabdelkawy.anilistunofficial.data.local.toAlertSetting
import io.github.youssefabdelkawy.anilistunofficial.data.local.toEntity
import io.github.youssefabdelkawy.anilistunofficial.domain.AlertSetting
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** The alert mode the user picked for each show. They're kept on the phone only, not on AniList. */
@Singleton
class AlertSettingsRepository @Inject constructor(private val dao: EpisodeAlertDao) {
    /** The settings by media id. Shows that aren't in the map use the default [AlertSetting]. */
    val settings: Flow<Map<Int, AlertSetting>> =
        dao.observeSettings().map { rows -> rows.associate { it.mediaId to it.toAlertSetting() } }

    suspend fun save(mediaId: Int, setting: AlertSetting) = dao.saveSetting(setting.toEntity(mediaId))
}
