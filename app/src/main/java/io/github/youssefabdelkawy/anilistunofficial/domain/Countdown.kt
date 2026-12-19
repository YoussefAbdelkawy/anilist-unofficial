package io.github.youssefabdelkawy.anilistunofficial.domain

/**
 * Turns AniList's `timeUntilAiring` (seconds) into short text such as "2d 4h", "3h 15m" or "12m".
 * Notification rules and other app logic go in this package.
 */
fun formatCountdown(secondsUntilAiring: Long): String {
    if (secondsUntilAiring <= 0) return "Aired"
    val totalMinutes = secondsUntilAiring / 60
    val days = totalMinutes / (24 * 60)
    val hours = (totalMinutes / 60) % 24
    val minutes = totalMinutes % 60
    return when {
        days > 0 -> "${days}d ${hours}h"
        hours > 0 -> "${hours}h ${minutes}m"
        minutes > 0 -> "${minutes}m"
        else -> "<1m"
    }
}

/** The time left split into the parts a clock shows. */
data class CountdownParts(val days: Long, val hours: Int, val minutes: Int, val seconds: Int)

/** Splits [secondsLeft] into days, hours, minutes and seconds. Time that has passed counts as zero. */
fun countdownParts(secondsLeft: Long): CountdownParts {
    val left = secondsLeft.coerceAtLeast(0)
    return CountdownParts(
        days = left / 86_400,
        hours = ((left / 3_600) % 24).toInt(),
        minutes = ((left / 60) % 60).toInt(),
        seconds = (left % 60).toInt()
    )
}

/** The headline above the flip clock, such as "Episode 12 airs in", or null when there's nothing to count down to. */
fun countdownHeadline(show: Show, nowEpochSeconds: Long): String? {
    val next = show.nextEpisode ?: return null
    return if (next.airingAtEpochSeconds > nowEpochSeconds) "Episode ${next.number} airs in" else null
}
