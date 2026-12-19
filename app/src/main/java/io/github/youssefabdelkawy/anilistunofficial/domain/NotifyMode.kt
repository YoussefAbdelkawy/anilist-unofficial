package io.github.youssefabdelkawy.anilistunofficial.domain

/** When the user wants to hear about a show's new episodes. */
enum class NotifyMode {
    /** One alert per new episode (a double episode is one alert). */
    EVERY_EPISODE,

    /** One alert once [AlertSetting.everyN] new episodes have aired, ready to binge. */
    EVERY_N,

    /** One alert when the last episode of the season airs. */
    SEASON_END,

    /** No alerts. The show stays on the list. */
    OFF
}

/**
 * A show's alert setting. [everyN] is kept even in other modes, so switching back remembers it.
 * [behind] is the show's own "you're behind" reminder; the default setting for new shows leaves it at
 * [ShowBehind.UseDefault].
 */
data class AlertSetting(
    val mode: NotifyMode = NotifyMode.EVERY_EPISODE,
    val everyN: Int = DEFAULT_EVERY_N,
    val behind: ShowBehind = ShowBehind.UseDefault
)

const val DEFAULT_EVERY_N = 3

/** The largest number the user can pick for a show whose episode count AniList doesn't know. */
const val MAX_EPISODE_COUNT = 99

/**
 * The numbers the user can pick for "every N episodes" or "N episodes behind" on a show with
 * [totalEpisodes] episodes: from 2 up to the episode count, since a 12-episode show can't be 13 behind.
 * With an unknown count (a long-running show, or the default for new shows) it goes up to [MAX_EPISODE_COUNT].
 */
fun episodeCountRange(totalEpisodes: Int?): IntRange {
    val max = (totalEpisodes ?: MAX_EPISODE_COUNT).coerceAtMost(MAX_EPISODE_COUNT)
    return MIN_EPISODE_COUNT..maxOf(MIN_EPISODE_COUNT, max)
}

private const val MIN_EPISODE_COUNT = 2

/**
 * The N actually used for a show with [totalEpisodes] episodes. A default of "every 5" given to a
 * 3-episode show waits for all 3 instead of never firing.
 */
fun AlertSetting.everyNFor(totalEpisodes: Int?): Int = everyN.coerceIn(episodeCountRange(totalEpisodes))

/** The setting as a short label, such as "Every 3 episodes", for a show with [totalEpisodes] episodes. */
fun modeLabel(setting: AlertSetting, totalEpisodes: Int? = null): String = when (setting.mode) {
    NotifyMode.EVERY_EPISODE -> "Every episode"
    NotifyMode.EVERY_N -> "Every ${setting.everyNFor(totalEpisodes)} episodes"
    NotifyMode.SEASON_END -> "When the season ends"
    NotifyMode.OFF -> "Off"
}

/**
 * What the hourly check remembers about one show between runs.
 *
 * [lastSeenEpisode] is the newest episode already handled, announced or not, so an episode is never
 * counted twice. [pendingFirstEpisode] and [pendingCount] are the episodes that aired but haven't been
 * announced yet, while an every-N or season-end show waits for its alert.
 */
data class AlertProgress(val lastSeenEpisode: Int = 0, val pendingFirstEpisode: Int? = null, val pendingCount: Int = 0)

/**
 * A show on the Watching list, with everything the check needs to decide on its alerts.
 * [seenEpisodes] is the user's progress on AniList.
 */
data class FollowedShow(
    val mediaId: Int,
    val title: String,
    val totalEpisodes: Int?,
    val status: AiringStatus,
    val setting: AlertSetting,
    val progress: AlertProgress,
    val seenEpisodes: Int = 0
)

/** The alerts to show now, and the new [AlertProgress] of every show that changed (by media id). */
data class AlertPlan(val alerts: List<EpisodeAlert>, val progress: Map<Int, AlertProgress>)

/**
 * Decides which alerts to show for [shows], given the episodes that [aired] since the last check.
 * Alerts come out in the order their newest episode aired.
 */
fun planAlerts(shows: List<FollowedShow>, aired: List<AiredEpisode>): AlertPlan {
    val airedByShow = aired.groupBy { it.mediaId }
    val alerts = mutableListOf<Pair<EpisodeAlert, Long>>()
    val progress = mutableMapOf<Int, AlertProgress>()
    for (show in shows) {
        val before = show.progress
        val new =
            airedByShow[show.mediaId].orEmpty()
                .filter { it.episode > before.lastSeenEpisode }
                .distinctBy { it.episode }
        // Nothing new and nothing waiting: nothing to decide.
        if (new.isEmpty() && before.pendingCount == 0) continue

        val lastSeen = maxOf(before.lastSeenEpisode, new.maxOfOrNull { it.episode } ?: 0)
        val title = new.maxByOrNull { it.airingAtEpochSeconds }?.title ?: show.title
        val airedAt = new.maxOfOrNull { it.airingAtEpochSeconds } ?: 0L
        val caughtUp = AlertProgress(lastSeenEpisode = lastSeen)

        val after =
            when (show.setting.mode) {
                NotifyMode.OFF -> caughtUp

                NotifyMode.EVERY_EPISODE -> {
                    if (new.isNotEmpty()) {
                        alerts += EpisodeAlert(show.mediaId, title, new.minOf { it.episode }, lastSeen) to airedAt
                    }
                    caughtUp
                }

                NotifyMode.EVERY_N, NotifyMode.SEASON_END -> {
                    val first = before.pendingFirstEpisode ?: new.minOfOrNull { it.episode } ?: lastSeen
                    val count = before.pendingCount + new.size
                    val isEveryN = show.setting.mode == NotifyMode.EVERY_N
                    val ready = if (isEveryN) {
                        count >= show.setting.everyNFor(
                            show.totalEpisodes
                        )
                    } else {
                        isSeasonOver(show, lastSeen)
                    }
                    if (ready) {
                        val kind = if (isEveryN) AlertKind.BINGE else AlertKind.SEASON_END
                        alerts += EpisodeAlert(show.mediaId, title, first, lastSeen, kind, count) to airedAt
                        caughtUp
                    } else {
                        AlertProgress(lastSeen, first, count)
                    }
                }
            }
        if (after != before) progress[show.mediaId] = after
    }
    return AlertPlan(alerts.sortedBy { it.second }.map { it.first }, progress)
}

/**
 * The season is over when its last episode has aired. When AniList doesn't know how many episodes
 * there are, it's over once AniList marks the show as finished.
 */
private fun isSeasonOver(show: FollowedShow, lastSeenEpisode: Int): Boolean {
    val total = show.totalEpisodes
    return (total != null && lastSeenEpisode >= total) || show.status == AiringStatus.FINISHED
}
