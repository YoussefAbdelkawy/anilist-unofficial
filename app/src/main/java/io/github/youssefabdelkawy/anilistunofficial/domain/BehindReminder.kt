package io.github.youssefabdelkawy.anilistunofficial.domain

/**
 * The general "you're behind" reminder, used by every Watching show that doesn't have its own: off,
 * or a reminder when the episodes that aired get [threshold] or more ahead of the user's AniList progress.
 */
data class BehindSetting(val enabled: Boolean = false, val threshold: Int = DEFAULT_BEHIND_THRESHOLD)

const val DEFAULT_BEHIND_THRESHOLD = 3

/** One show's own "you're behind" reminder. */
sealed interface ShowBehind {
    /** Follow the general [BehindSetting]. */
    data object UseDefault : ShowBehind

    /** No reminders for this show, whatever the general setting says. */
    data object Off : ShowBehind

    /** Remind at [threshold] episodes behind, whatever the general setting says. */
    data class At(val threshold: Int) : ShowBehind
}

/**
 * How far behind the user must be on [show] before it's reminded, or null for no reminders. A threshold
 * above the show's episode count is lowered to it.
 */
fun behindThreshold(show: FollowedShow, general: BehindSetting): Int? {
    if (show.setting.mode == NotifyMode.OFF) return null
    val threshold =
        when (val own = show.setting.behind) {
            ShowBehind.UseDefault -> general.threshold.takeIf { general.enabled }
            ShowBehind.Off -> null
            is ShowBehind.At -> own.threshold
        }
    return threshold?.coerceIn(episodeCountRange(show.totalEpisodes))
}

/** A reminder that the user has [behind] aired episodes of a show left to watch. */
data class BehindAlert(val mediaId: Int, val title: String, val behind: Int, val seen: Int, val latestEpisode: Int)

/**
 * Picks the shows to send a "you're behind" reminder for, given the episodes that [aired] since the
 * last check. A show gets one when a new episode takes it from under the threshold to at or over it,
 * so it's reminded once, and again only after the user catches up and falls behind again. Each show
 * uses its own threshold, or the [general] one (see [behindThreshold]). Shows whose alerts are off get
 * none. [shows] carry their progress from before this check.
 */
fun behindAlerts(shows: List<FollowedShow>, aired: List<AiredEpisode>, general: BehindSetting): List<BehindAlert> {
    val airedByShow = aired.groupBy { it.mediaId }
    return shows.mapNotNull { show ->
        val threshold = behindThreshold(show, general) ?: return@mapNotNull null
        val new = airedByShow[show.mediaId].orEmpty().filter { it.episode > show.progress.lastSeenEpisode }
        if (new.isEmpty()) return@mapNotNull null
        val latest = new.maxOf { it.episode }
        // For a show the check hasn't seen before, count from just before its first new episode.
        val latestBefore = maxOf(show.progress.lastSeenEpisode, new.minOf { it.episode } - 1)
        val behindBefore = latestBefore - show.seenEpisodes
        val behindNow = latest - show.seenEpisodes
        if (behindBefore < threshold && behindNow >= threshold) {
            val title = new.maxBy { it.airingAtEpochSeconds }.title
            BehindAlert(show.mediaId, title, behindNow, show.seenEpisodes, latest)
        } else {
            null
        }
    }
}

/** The reminder text under the show's title, such as "You're 3 episodes behind (seen 5 of 8)". */
fun behindText(alert: BehindAlert): String =
    "You're ${alert.behind} episodes behind (seen ${alert.seen} of ${alert.latestEpisode})"

/** The setting as a short label, such as "At 3 episodes". */
fun behindLabel(setting: BehindSetting): String = if (setting.enabled) "At ${setting.threshold} episodes" else "Off"

/** A show's own reminder as a short label, such as "At 3 episodes" or "Default (Off)". */
fun behindLabel(own: ShowBehind, general: BehindSetting): String = when (own) {
    ShowBehind.UseDefault -> "Default (${behindLabel(general)})"
    ShowBehind.Off -> "Off"
    is ShowBehind.At -> "At ${own.threshold} episodes"
}
