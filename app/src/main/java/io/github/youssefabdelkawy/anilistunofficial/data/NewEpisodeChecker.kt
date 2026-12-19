package io.github.youssefabdelkawy.anilistunofficial.data

import io.github.youssefabdelkawy.anilistunofficial.data.auth.AuthRepository
import io.github.youssefabdelkawy.anilistunofficial.data.local.EpisodeAlertDao
import io.github.youssefabdelkawy.anilistunofficial.data.local.MyListDao
import io.github.youssefabdelkawy.anilistunofficial.data.local.toAlertProgress
import io.github.youssefabdelkawy.anilistunofficial.data.local.toAlertSetting
import io.github.youssefabdelkawy.anilistunofficial.data.local.toEntity
import io.github.youssefabdelkawy.anilistunofficial.data.local.toListEntry
import io.github.youssefabdelkawy.anilistunofficial.domain.AlertProgress
import io.github.youssefabdelkawy.anilistunofficial.domain.FollowedShow
import io.github.youssefabdelkawy.anilistunofficial.domain.behindAlerts
import io.github.youssefabdelkawy.anilistunofficial.domain.checkWindowStart
import io.github.youssefabdelkawy.anilistunofficial.domain.planAlerts
import io.github.youssefabdelkawy.anilistunofficial.notifications.EpisodeNotifier
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException

/**
 * The work behind the hourly check: finds episodes of the user's Watching shows that aired since
 * the last check and notifies about them as each show's alert mode says (see planAlerts). Throws on
 * network or API errors so the check can be retried.
 */
@Singleton
class NewEpisodeChecker @Inject constructor(
    private val auth: AuthRepository,
    private val myList: MyListRepository,
    private val api: AniListRepository,
    private val myListDao: MyListDao,
    private val alertDao: EpisodeAlertDao,
    private val defaultAlert: DefaultAlertStore,
    private val behindReminder: BehindReminderStore,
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

        val watching = myListDao.getWatching().mapNotNull { it.toListEntry() }
        val ids = watching.map { it.show.id }
        val aired = api.getAiredEpisodes(ids, afterEpochSeconds = start, untilEpochSeconds = nowEpochSeconds)
        val settings = alertDao.getSettings(ids).associate { it.mediaId to it.toAlertSetting() }
        // Only shows the list refresh couldn't reach have no setting yet: they get the default.
        val default = defaultAlert.get()
        val progress = alertDao.getProgress(ids).associate { it.mediaId to it.toAlertProgress() }
        val shows =
            watching.map { entry ->
                val show = entry.show
                FollowedShow(
                    mediaId = show.id,
                    title = show.title,
                    totalEpisodes = show.totalEpisodes,
                    status = show.status,
                    setting = settings[show.id] ?: default,
                    progress = progress[show.id] ?: AlertProgress(),
                    seenEpisodes = entry.progress
                )
            }
        val plan = planAlerts(shows, aired)
        val behind = behindAlerts(shows, aired, behindReminder.get())

        plan.alerts.forEach(notifier::show)
        behind.forEach(notifier::showBehind)
        alertDao.saveCheck(plan.progress.map { (mediaId, p) -> p.toEntity(mediaId) }, nowEpochSeconds)
    }
}
