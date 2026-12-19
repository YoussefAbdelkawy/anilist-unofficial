package io.github.youssefabdelkawy.anilistunofficial.domain

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * A show with everything its page shows. [otherTitle] is the English or native title when it differs
 * from the main one. [upcoming] lists episodes that haven't aired yet, soonest first. [related] is the
 * rest of the franchise (other seasons, movies, the manga or light novel), in [relationOrder].
 */
data class ShowDetails(
    val show: Show,
    val otherTitle: String?,
    val bannerUrl: String?,
    val description: Description?,
    val format: String?,
    val minutesPerEpisode: Int?,
    val season: Season?,
    val studio: String?,
    val genres: List<String>,
    val averageScore: Int?,
    val siteUrl: String,
    val upcoming: List<NextEpisode>,
    val trailer: Trailer? = null,
    val related: List<RelatedMedia> = emptyList(),
    val recommendations: List<MediaCard> = emptyList(),
    val characters: List<CastMember> = emptyList(),
    val staff: List<StaffMember> = emptyList()
)

/** A character, voice actor or staff member: a name, a picture and their page on AniList. */
data class Person(val id: Int, val name: String, val imageUrl: String?, val siteUrl: String)

/**
 * A character and who voices them. [role] is "Main", "Supporting" or "Background". [english] is null
 * when the show has no English dub (or AniList doesn't list one).
 */
data class CastMember(val character: Person, val role: String, val japanese: Person?, val english: Person?)

/** Someone who worked on the show and what they did, such as "Director" or "Original Creator". */
data class StaffMember(val person: Person, val role: String)

/** AniList's character role as a label. */
fun characterRoleLabel(role: String?): String = when (role) {
    "MAIN" -> "Main"
    "SUPPORTING" -> "Supporting"
    "BACKGROUND" -> "Background"
    else -> ""
}

/**
 * Staff as AniList lists them, but one card per person: someone credited twice, such as
 * "Director" and "Storyboard (ep 1)", gets both roles on one card.
 */
fun mergeStaffRoles(staff: List<StaffMember>): List<StaffMember> = staff
    .groupBy { it.person.id }
    .values
    .map { credits ->
        StaffMember(
            credits.first().person,
            credits.map {
                it.role
            }.filter { it.isNotBlank() }.distinct().joinToString(", ")
        )
    }

/**
 * An anime or manga shown as a cover with its title. [isAnime] shows can open on their page in the
 * app; anything else opens on AniList at [siteUrl].
 */
data class MediaCard(val id: Int, val title: String, val coverUrl: String?, val isAnime: Boolean, val siteUrl: String)

/** Another entry of the same franchise, and how it relates, such as "Sequel" or "Source". */
data class RelatedMedia(val media: MediaCard, val relation: String, val format: String?, val status: String?)

/** A show's trailer: [watchUrl] opens it in YouTube or the browser. */
data class Trailer(val watchUrl: String, val thumbnailUrl: String?)

/**
 * A trailer from AniList's site name and video id, or null for a site the app can't link to.
 * AniList only uses YouTube and Dailymotion.
 */
fun trailerOf(site: String?, id: String?, thumbnail: String?): Trailer? {
    if (id.isNullOrBlank()) return null
    return when (site?.lowercase()) {
        "youtube" ->
            Trailer("https://www.youtube.com/watch?v=$id", thumbnail ?: "https://i.ytimg.com/vi/$id/hqdefault.jpg")
        "dailymotion" -> Trailer("https://www.dailymotion.com/video/$id", thumbnail)
        else -> null
    }
}

/** The order relations are listed in: the source first, then the story in order, then the rest. */
private val relationOrder =
    listOf(
        "SOURCE", "PREQUEL", "SEQUEL", "PARENT", "SIDE_STORY", "SPIN_OFF", "ALTERNATIVE", "ADAPTATION",
        "SUMMARY", "COMPILATION", "CONTAINS", "CHARACTER", "OTHER"
    )

/** Sorts [related] by [relationOrder], keeping AniList's order within each kind. */
fun sortRelations(related: List<Pair<String, RelatedMedia>>): List<RelatedMedia> = related
    .sortedBy { (type, _) -> relationOrder.indexOf(type).let { if (it < 0) relationOrder.size else it } }
    .map { it.second }

/** AniList's relation type as a label, such as "Side story". */
fun relationLabel(type: String): String = when (type) {
    "SOURCE" -> "Source"
    "PREQUEL" -> "Prequel"
    "SEQUEL" -> "Sequel"
    "PARENT" -> "Parent story"
    "SIDE_STORY" -> "Side story"
    "SPIN_OFF" -> "Spin-off"
    "ALTERNATIVE" -> "Alternative"
    "ADAPTATION" -> "Adaptation"
    "SUMMARY" -> "Summary"
    "COMPILATION" -> "Compilation"
    "CONTAINS" -> "Contains"
    "CHARACTER" -> "Shared characters"
    else -> "Related"
}

/** AniList's release status as a label, such as "Finished". */
fun releaseStatusLabel(status: String?): String? = when (status) {
    "FINISHED" -> "Finished"
    "RELEASING" -> "Releasing"
    "NOT_YET_RELEASED" -> "Not yet released"
    "CANCELLED" -> "Cancelled"
    "HIATUS" -> "On hiatus"
    else -> null
}

/**
 * A show's synopsis. [html] keeps AniList's italics, bold and line breaks, with at most one blank line
 * between paragraphs. [source] is the credit AniList puts at the end, such as "Crunchyroll", taken out
 * so it can be shown on its own.
 */
data class Description(val html: String, val source: String?)

private val sourceLine = Regex("""^\(?\s*source:\s*(.+?)\s*\)?$""", RegexOption.IGNORE_CASE)
private val writtenByLine = Regex("""^\[\s*written by\s+(.+?)\s*]$""", RegexOption.IGNORE_CASE)

/**
 * Tidies an AniList description for the show page: line breaks become paragraphs, empty lines are
 * squeezed, and a closing "(Source: ...)" or "[Written by ...]" line becomes [Description.source].
 */
fun parseDescription(raw: String?): Description? {
    if (raw.isNullOrBlank()) return null
    val lines =
        raw
            // AniList puts a line break after most <br> tags: the pair is one break.
            .replace(Regex("(?i)<br\\s*/?>[ \\t]*\\r?\\n?"), "\n")
            .split(Regex("\\r?\\n"))
            .map { it.trim() }
            .toMutableList()
    while (lines.isNotEmpty() && plainText(lines.last()).isBlank()) lines.removeAt(lines.lastIndex)
    val last = lines.lastOrNull()?.let(::plainText)?.trim()
    val source = last?.let { sourceLine.find(it) ?: writtenByLine.find(it) }?.groupValues?.get(1)
    if (source != null) lines.removeAt(lines.lastIndex)
    val html =
        lines
            .joinToString("\n")
            .split(Regex("\n(\\s*\n)+"))
            .map { it.trim() }
            .filter { plainText(it).isNotBlank() }
            .joinToString("<br><br>") { it.replace("\n", "<br>") }
    return if (html.isEmpty()) null else Description(html, source)
}

/** [html] without tags or escaped characters. */
private fun plainText(html: String): String = cleanDescription(html).orEmpty()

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
