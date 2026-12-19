package io.github.youssefabdelkawy.anilistunofficial.domain

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * A show with everything its page shows. [otherTitle] is the English or native title when it differs
 * from the main one. [upcoming] lists episodes that haven't aired yet, soonest first.
 */
data class ShowDetails(
    val show: Show,
    val otherTitle: String?,
    val bannerUrl: String?,
    val description: String?,
    val format: String?,
    val minutesPerEpisode: Int?,
    val season: Season?,
    val studio: String?,
    val genres: List<String>,
    val averageScore: Int?,
    val siteUrl: String,
    val upcoming: List<NextEpisode>
)

/**
 * AniList descriptions carry some HTML even when asked for plain text: line breaks, italics and
 * escaped characters. This turns them into plain text with at most one blank line between paragraphs.
 */
fun cleanDescription(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    return raw
        .replace(Regex("(?i)<br\\s*/?>"), "\n")
        .replace(Regex("<[^>]+>"), "")
        .replace("&quot;", "\"")
        .replace("&#039;", "'")
        .replace("&apos;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace(Regex("[ \\t]+\\n"), "\n")
        .replace(Regex("\\n{3,}"), "\n\n")
        .trim()
        .ifEmpty { null }
}

/** "TV · 12 episodes · 24 min", with only the parts AniList knows. */
fun detailsSummary(format: String?, episodes: Int?, minutesPerEpisode: Int?): String? = listOfNotNull(
    format,
    episodes?.let { if (it == 1) "1 episode" else "$it episodes" },
    minutesPerEpisode?.let { "$it min" }
).joinToString(" · ").ifEmpty { null }

private val airTimeFormat = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm", Locale.ENGLISH)

/** When an episode airs, in the phone's time zone, such as "Sat 27 Dec, 17:30". */
fun formatAirTime(epochSeconds: Long, zone: ZoneId): String =
    airTimeFormat.format(Instant.ofEpochSecond(epochSeconds).atZone(zone))
