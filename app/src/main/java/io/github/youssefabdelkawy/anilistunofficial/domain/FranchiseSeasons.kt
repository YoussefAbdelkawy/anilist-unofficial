package io.github.youssefabdelkawy.anilistunofficial.domain

/**
 * One season of a show as the season walk sees it: the card to show, when it started (as yyyymmdd,
 * or null when AniList doesn't know) and the ids of the seasons right before and after it.
 */
data class SeasonLink(val card: MediaCard, val startDate: Int?, val neighbours: List<Int>)

/** The formats that count as a season: TV series and web series, not movies, specials or OVAs. */
val SEASON_FORMATS = setOf("TV", "TV_SHORT", "ONA")

/** The relation types that lead from one season to the next. */
private val SEASON_RELATIONS = setOf("PREQUEL", "SEQUEL")

/** The neighbours of a season: anime that are its prequel or sequel and are seasons themselves. */
fun seasonNeighbours(edges: List<SeasonEdge>): List<Int> = edges
    .filter { it.relationType in SEASON_RELATIONS && it.isAnime && it.format in SEASON_FORMATS }
    .map { it.mediaId }
    .distinct()

/** A relation of a season, with only what [seasonNeighbours] needs. */
data class SeasonEdge(val relationType: String?, val mediaId: Int, val isAnime: Boolean, val format: String?)

/**
 * Every season of the show [startId] belongs to, oldest first, found by walking from season to season
 * through prequels and sequels. [fetch] gets one season, or null if it can't. At most [maxFetches]
 * seasons are fetched, so a very long franchise shows the seasons nearest to [startId].
 */
inline fun walkSeasons(
    startId: Int,
    maxFetches: Int = MAX_SEASON_FETCHES,
    fetch: (Int) -> SeasonLink?
): List<SeasonLink> {
    val found = mutableMapOf<Int, SeasonLink>()
    val queue = ArrayDeque(listOf(startId))
    val queued = mutableSetOf(startId)
    while (queue.isNotEmpty() && found.size < maxFetches) {
        val id = queue.removeFirst()
        val link = fetch(id) ?: continue
        found[id] = link
        link.neighbours.filter { queued.add(it) }.forEach(queue::addLast)
    }
    return orderSeasons(found.values)
}

const val MAX_SEASON_FETCHES = 12

/** Seasons in the order they started. A season with no start date goes last. */
fun orderSeasons(seasons: Collection<SeasonLink>): List<SeasonLink> =
    seasons.sortedWith(compareBy<SeasonLink> { it.startDate ?: Int.MAX_VALUE }.thenBy { it.card.id })

/** A start date as yyyymmdd for sorting; an unknown month or day counts as the first. */
fun startDateKey(year: Int?, month: Int?, day: Int?): Int? = year?.let { it * 10_000 + (month ?: 1) * 100 + (day ?: 1) }
