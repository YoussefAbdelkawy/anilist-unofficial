package io.github.youssefabdelkawy.anilistunofficial.domain

/** Which of the user's AniList lists a show is on. Rewatching counts as Watching. */
enum class MyList { WATCHING, PLANNING }

/** A show on one of the user's lists, with how many episodes they've seen. */
data class ListEntry(val show: Show, val list: MyList, val progress: Int)

/**
 * Soonest next episode first. Shows without a date (finished, on hiatus, not scheduled) go last,
 * in title order.
 */
fun List<ListEntry>.sortedBySoonestEpisode(): List<ListEntry> = sortedWith(
    compareBy<ListEntry> { it.show.nextEpisode == null }
        .thenBy { it.show.nextEpisode?.airingAtEpochSeconds }
        .thenBy { it.show.title.lowercase() }
)

/** The progress line under a show, such as "Seen 5 of 12". Planning shows say how long they are instead. */
fun progressLine(entry: ListEntry): String? {
    val total = entry.show.totalEpisodes
    return when {
        entry.list == MyList.PLANNING -> total?.let { "$it episodes" }
        total != null -> "Seen ${entry.progress} of $total"
        else -> "Seen ${entry.progress}"
    }
}
