package io.github.youssefabdelkawy.anilistunofficial.domain

/** The AniList list an imported show goes on. Rewatching is AniList's "Repeating". */
enum class ImportStatus(val label: String) {
    WATCHING("Watching"),
    COMPLETED("Completed"),
    ON_HOLD("Paused"),
    DROPPED("Dropped"),
    PLANNING("Planning"),
    REWATCHING("Rewatching")
}

/** A date from another tracker. Any part can be missing: MyAnimeList writes 0000-00-00 for "no date". */
data class ImportDate(val year: Int?, val month: Int?, val day: Int?)

/**
 * One show from another tracker. It is found on AniList by [aniListId] when the tracker knows it
 * (Kitsu often does), otherwise by its MyAnimeList id. [score] is out of 100.
 */
data class ImportEntry(
    val malId: Int?,
    val title: String,
    val status: ImportStatus,
    val progress: Int = 0,
    val score: Int? = null,
    val startedOn: ImportDate? = null,
    val finishedOn: ImportDate? = null,
    val rewatchCount: Int = 0,
    val notes: String? = null,
    val aniListId: Int? = null
) {
    /** Tells shows apart within one list, whichever id they came with. */
    val key: String get() = aniListId?.let { "anilist:$it" } ?: "mal:$malId"
}

/** An imported show that was found on AniList, with its AniList id. */
data class ImportMatch(val mediaId: Int, val entry: ImportEntry)

/**
 * What an import will do: [toAdd] goes on the user's AniList lists, [alreadyOnList] is left alone because
 * the user already has it on AniList, and [notFound] has no AniList page linked to its MyAnimeList id.
 */
data class ImportPlan(
    val toAdd: List<ImportMatch>,
    val alreadyOnList: List<ImportEntry>,
    val notFound: List<ImportEntry>
) {
    val total: Int get() = toAdd.size + alreadyOnList.size + notFound.size
}

/**
 * Reads a MyAnimeList status. Exports write it as text ("Plan to Watch"), MyAnimeList's API as
 * "plan_to_watch", and some older tools as numbers (1 watching, 2 completed, 3 on hold, 4 dropped,
 * 6 plan to watch).
 * A show marked as being rewatched goes on AniList's Rewatching list. Unknown values give null.
 */
fun malStatus(text: String?, rewatching: Boolean = false): ImportStatus? {
    val status =
        when (text?.trim()?.lowercase()) {
            "watching", "1" -> ImportStatus.WATCHING
            "completed", "2" -> ImportStatus.COMPLETED
            "on-hold", "on hold", "on_hold", "3" -> ImportStatus.ON_HOLD
            "dropped", "4" -> ImportStatus.DROPPED
            "plan to watch", "plan_to_watch", "6" -> ImportStatus.PLANNING
            else -> return null
        }
    return status.rewatchingIf(rewatching)
}

/** Reads a Kitsu library status: current, completed, on_hold, dropped or planned. */
fun kitsuStatus(text: String?, rewatching: Boolean = false): ImportStatus? {
    val status =
        when (text?.trim()?.lowercase()) {
            "current" -> ImportStatus.WATCHING
            "completed" -> ImportStatus.COMPLETED
            "on_hold" -> ImportStatus.ON_HOLD
            "dropped" -> ImportStatus.DROPPED
            "planned" -> ImportStatus.PLANNING
            else -> return null
        }
    return status.rewatchingIf(rewatching)
}

/** Kitsu scores go from 2 to 20 (its "rating twenty"); AniList stores them out of 100. */
fun kitsuScore(ratingTwenty: Int?): Int? = ratingTwenty?.takeIf { it in 1..20 }?.times(5)

/** A show being rewatched goes on AniList's Rewatching list, if it was Watching or Completed. */
private fun ImportStatus.rewatchingIf(rewatching: Boolean): ImportStatus {
    val canRewatch = this == ImportStatus.WATCHING || this == ImportStatus.COMPLETED
    return if (rewatching && canRewatch) ImportStatus.REWATCHING else this
}

/** MyAnimeList scores go from 1 to 10 (0 means not scored); AniList stores them out of 100. */
fun malScore(text: String?): Int? = text?.trim()?.toIntOrNull()?.takeIf { it in 1..10 }?.times(10)

/**
 * Reads a "2024-04-07" date, or a shorter "2024-04" or "2024" one. Zero parts ("2024-04-00") count as
 * unknown; no known part gives null. A time after the date ("2024-04-07T16:07:56Z") is ignored.
 */
fun malDate(text: String?): ImportDate? {
    val parts = text?.trim()?.take(10)?.split("-")?.map { it.toIntOrNull() } ?: return null
    if (parts.size !in 1..3) return null
    val date =
        ImportDate(
            year = parts[0]?.takeIf { it in 1900..2100 },
            month = parts.getOrNull(1)?.takeIf { it in 1..12 },
            day = parts.getOrNull(2)?.takeIf { it in 1..31 }
        )
    return date.takeUnless { it.year == null && it.month == null && it.day == null }
}

/**
 * Sorts imported shows into what to add, what is already on the user's AniList lists, and what AniList
 * doesn't know. [aniListIdOfMal] maps MyAnimeList ids to AniList ids, for shows that came without an
 * AniList id; [onMyList] holds the AniList ids already on the user's lists. A show listed twice is
 * only counted once.
 */
fun planImport(entries: List<ImportEntry>, aniListIdOfMal: Map<Int, Int>, onMyList: Set<Int>): ImportPlan {
    val toAdd = mutableListOf<ImportMatch>()
    val alreadyOnList = mutableListOf<ImportEntry>()
    val notFound = mutableListOf<ImportEntry>()
    val adding = mutableSetOf<Int>()
    for (entry in entries.distinctBy { it.key }) {
        val mediaId = entry.aniListId ?: entry.malId?.let { aniListIdOfMal[it] }
        when {
            mediaId == null -> notFound += entry
            mediaId in onMyList || mediaId in adding -> alreadyOnList += entry
            else -> {
                toAdd += ImportMatch(mediaId, entry)
                adding += mediaId
            }
        }
    }
    return ImportPlan(toAdd, alreadyOnList, notFound)
}

/** Seconds between saves: AniList allows 30 requests a minute while it is under heavy load. */
const val IMPORT_SECONDS_PER_SHOW = 2

/** How long adding [count] shows will take, such as "about 4 minutes". */
fun importTimeLabel(count: Int): String {
    val minutes = (count * IMPORT_SECONDS_PER_SHOW + 59) / 60
    return when {
        count * IMPORT_SECONDS_PER_SHOW < 45 -> "under a minute"
        minutes <= 1 -> "about a minute"
        else -> "about $minutes minutes"
    }
}
