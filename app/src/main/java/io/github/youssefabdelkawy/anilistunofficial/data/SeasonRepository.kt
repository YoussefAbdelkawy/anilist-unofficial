package io.github.youssefabdelkawy.anilistunofficial.data

import io.github.youssefabdelkawy.anilistunofficial.data.local.SeasonDao
import io.github.youssefabdelkawy.anilistunofficial.data.local.toChartShow
import io.github.youssefabdelkawy.anilistunofficial.data.local.toEntity
import io.github.youssefabdelkawy.anilistunofficial.domain.ChartShow
import io.github.youssefabdelkawy.anilistunofficial.domain.Season
import io.github.youssefabdelkawy.anilistunofficial.domain.isSeasonCacheFresh
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The seasonal chart. The screen reads the saved copy of a season, so seasons seen before open at once
 * and offline; [refresh] downloads a fresh copy from AniList and save it.
 */
@Singleton
class SeasonRepository @Inject constructor(private val api: AniListRepository, private val dao: SeasonDao) {
    fun shows(season: Season): Flow<List<ChartShow>> =
        dao.observeShows(season.key).map { rows -> rows.map { it.toChartShow() } }

    /** Whether the saved copy of the season is recent enough to show without downloading it again. */
    suspend fun isSaved(season: Season): Boolean = isSeasonCacheFresh(dao.getFetchedAt(season.key), nowEpochSeconds())

    /** Downloads the season and saves it, replacing the saved copy. */
    suspend fun refresh(season: Season) {
        val shows = api.getSeason(season)
        val now = nowEpochSeconds()
        dao.replaceSeason(
            seasonKey = season.key,
            shows = shows.mapIndexed { index, show -> show.toEntity(season.key, index) },
            fetchedAtEpochSeconds = now,
            forgetBeforeEpochSeconds = now - FORGET_AFTER_SECONDS
        )
    }

    private fun nowEpochSeconds() = System.currentTimeMillis() / 1000

    private companion object {
        /** Seasons not opened for 30 days are deleted from the phone. */
        const val FORGET_AFTER_SECONDS = 30L * 24 * 3600
    }
}
