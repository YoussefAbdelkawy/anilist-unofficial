package io.github.youssefabdelkawy.anilistunofficial.data

import io.github.youssefabdelkawy.anilistunofficial.data.auth.AuthRepository
import io.github.youssefabdelkawy.anilistunofficial.data.local.EpisodeAlertDao
import io.github.youssefabdelkawy.anilistunofficial.data.local.MyListDao
import io.github.youssefabdelkawy.anilistunofficial.data.local.NotifiedEpisodeEntity
import io.github.youssefabdelkawy.anilistunofficial.domain.checkWindowStart
import io.github.youssefabdelkawy.anilistunofficial.domain.newEpisodeAlerts
import io.github.youssefabdelkawy.anilistunofficial.notifications.EpisodeNotifier
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException

/**
 * The work behind the hourly check: finds episodes of the user's Watching shows that aired since
 * the last check and notifies about each one once. Throws on network or API errors so the check
 * can be retried.
 */
@Singleton
class NewEpisodeChecker @Inject constructor(
    private val auth: AuthRepository,
    private val myList: MyListRepository,
    private val api: AniListRepository,
    private val myListDao: MyListDao,
    private val alertDao: EpisodeAlertDao,
    private val notifier: EpisodeNotifier
) {
    suspend fun check(nowEpochSeconds: Long = System.currentTimeMillis() / 1000) {
        if (!auth.state.value.isLoggedIn) return

        // Pick up shows added on AniList since the app was last opened. If this fails, the saved list is used.
        try {
            myList.refresh()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // A rejected token logs the user out (see AuthInterceptor): stop here, there's nobody to notify.
            if (!auth.state.value.isLoggedIn) return
        }

        val start = checkWindowStart(alertDao.getLastCheckedAt(), nowEpochSeconds)
        if (start == null) {
            alertDao.saveCheck(emptyList(), nowEpochSeconds)
            return
        }

        val watchingIds = myListDao.getWatching().map { it.mediaId }
        val aired = api.getAiredEpisodes(watchingIds, afterEpochSeconds = start, untilEpochSeconds = nowEpochSeconds)
        val lastNotified =
            alertDao.getNotified(aired.map { it.mediaId }.distinct()).associate { it.mediaId to it.episode }
        val alerts = newEpisodeAlerts(aired, lastNotified)

        alerts.forEach(notifier::show)
        alertDao.saveCheck(alerts.map { NotifiedEpisodeEntity(it.mediaId, it.lastEpisode) }, nowEpochSeconds)
    }
}
