package io.github.youssefabdelkawy.anilistunofficial.domain

/** An episode that has aired, from AniList's airing schedule. */
data class AiredEpisode(val mediaId: Int, val title: String, val episode: Int, val airingAtEpochSeconds: Long)

/**
 * One notification for one show. [firstEpisode] and [lastEpisode] differ when more than one new
 * episode aired since the last alert (a double episode, or the phone was offline for a while).
 */
data class EpisodeAlert(val mediaId: Int, val title: String, val firstEpisode: Int, val lastEpisode: Int)

/** How far back a check looks, at most. A phone that was off for a week doesn't get a week of alerts. */
const val MAX_LOOKBACK_SECONDS = 2 * 24 * 60 * 60L

/**
 * Checks overlap the previous one by this much, so an episode AniList adds a little late isn't missed.
 * The "last notified episode" per show stops it being sent twice.
 */
const val CHECK_OVERLAP_SECONDS = 60 * 60L

/**
 * Where the next check should start looking for aired episodes, or null on the very first check:
 * that one only sets the starting point, so a new install doesn't announce episodes from before it.
 */
fun checkWindowStart(lastCheckedAtEpochSeconds: Long?, nowEpochSeconds: Long): Long? {
    if (lastCheckedAtEpochSeconds == null) return null
    return maxOf(lastCheckedAtEpochSeconds - CHECK_OVERLAP_SECONDS, nowEpochSeconds - MAX_LOOKBACK_SECONDS)
}

/**
 * Picks the episodes to announce: per show, the ones newer than the last episode already announced
 * ([lastNotified], by media id). Shows come out in the order their newest episode aired.
 */
fun newEpisodeAlerts(aired: List<AiredEpisode>, lastNotified: Map<Int, Int>): List<EpisodeAlert> = aired
    .filter { it.episode > (lastNotified[it.mediaId] ?: 0) }
    .groupBy { it.mediaId }
    .values
    .sortedBy { episodes -> episodes.maxOf { it.airingAtEpochSeconds } }
    .map { episodes ->
        EpisodeAlert(
            mediaId = episodes.first().mediaId,
            title = episodes.maxBy { it.airingAtEpochSeconds }.title,
            firstEpisode = episodes.minOf { it.episode },
            lastEpisode = episodes.maxOf { it.episode }
        )
    }

/** The notification text under the show's title, such as "Episode 8 is out" or "Episodes 7 and 8 are out". */
fun alertText(alert: EpisodeAlert): String = when (alert.lastEpisode - alert.firstEpisode) {
    0 -> "Episode ${alert.lastEpisode} is out"
    1 -> "Episodes ${alert.firstEpisode} and ${alert.lastEpisode} are out"
    else -> "Episodes ${alert.firstEpisode} to ${alert.lastEpisode} are out"
}
