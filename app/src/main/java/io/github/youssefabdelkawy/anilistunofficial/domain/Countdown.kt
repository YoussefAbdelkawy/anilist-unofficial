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
