package io.github.youssefabdelkawy.anilistunofficial.domain

/** An episode that has aired, from AniList's airing schedule. */
data class AiredEpisode(val mediaId: Int, val title: String, val episode: Int, val airingAtEpochSeconds: Long)

/** What an alert is about, which sets its text. */
enum class AlertKind {
    /** New episodes of an every-episode show. */
    NEW_EPISODES,

    /** An every-N show has N new episodes ready to binge. */
    BINGE,

    /** The last episode of a season-end show has aired. */
    SEASON_END
}

/**
 * One notification for one show, about episodes [firstEpisode] to [lastEpisode]. They differ when more
 * than one new episode is announced at once (a double episode, a binge, or the phone was offline).
 * [episodeCount] is how many of them aired, which is less than the span if AniList skipped a number.
 */
data class EpisodeAlert(
    val mediaId: Int,
    val title: String,
    val firstEpisode: Int,
    val lastEpisode: Int,
    val kind: AlertKind = AlertKind.NEW_EPISODES,
    val episodeCount: Int = lastEpisode - firstEpisode + 1
)

/** How far back a check looks, at most. A phone that was off for a week doesn't get a week of alerts. */
const val MAX_LOOKBACK_SECONDS = 2 * 24 * 60 * 60L

/**
 * Checks overlap the previous one by this much, so an episode AniList adds a little late isn't missed.
 * The last episode seen per show stops it being counted twice.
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
 * The notification text under the show's title, such as "Episode 8 is out",
 * "3 new episodes are ready to binge" or "The final episode (12) is out".
 */
fun alertText(alert: EpisodeAlert): String = when (alert.kind) {
    AlertKind.NEW_EPISODES -> when (alert.lastEpisode - alert.firstEpisode) {
        0 -> "Episode ${alert.lastEpisode} is out"
        1 -> "Episodes ${alert.firstEpisode} and ${alert.lastEpisode} are out"
        else -> "Episodes ${alert.firstEpisode} to ${alert.lastEpisode} are out"
    }

    AlertKind.BINGE ->
        "${alert.episodeCount} new episodes are ready to binge (${episodeRange(alert)})"

    AlertKind.SEASON_END -> when (alert.episodeCount) {
        1 -> "The final episode (${alert.lastEpisode}) is out"
        else -> "The season is over: ${alert.episodeCount} new episodes to binge (${episodeRange(alert)})"
    }
}

private fun episodeRange(alert: EpisodeAlert): String = if (alert.firstEpisode == alert.lastEpisode) {
    "episode ${alert.lastEpisode}"
} else {
    "episodes ${alert.firstEpisode} to ${alert.lastEpisode}"
}
