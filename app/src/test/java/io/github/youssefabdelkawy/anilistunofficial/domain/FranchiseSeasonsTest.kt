package io.github.youssefabdelkawy.anilistunofficial.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class FranchiseSeasonsTest {
    private fun link(id: Int, start: Int?, vararg neighbours: Int) =
        SeasonLink(MediaCard(id, "Season $id", null, true, ""), start, neighbours.toList())

    // Season 1 (id 10) -> Season 2 (id 20) -> Season 3 (id 30), opened from season 2.
    private val franchise =
        mapOf(10 to link(10, 2017_10_03, 20), 20 to link(20, 2018_10_02, 10, 30), 30 to link(30, 2019_10_01, 20))

    @Test
    fun walksBothWaysAndOrdersByStart() =
        assertEquals(listOf(10, 20, 30), walkSeasons(20) { franchise[it] }.map { it.card.id })

    @Test
    fun stopsAfterTheLimit() = assertEquals(2, walkSeasons(20, maxFetches = 2) { franchise[it] }.size)

    @Test
    fun skipsSeasonsThatFailToLoad() =
        assertEquals(listOf(20, 30), walkSeasons(20) { if (it == 10) null else franchise[it] }.map { it.card.id })

    @Test
    fun aShowWithOneSeason() = assertEquals(1, walkSeasons(1) { link(1, null) }.size)

    @Test
    fun neighboursAreOnlyAnimeSeasons() = assertEquals(
        listOf(2),
        seasonNeighbours(
            listOf(
                SeasonEdge("SEQUEL", 2, isAnime = true, format = "TV"),
                SeasonEdge("SEQUEL", 3, isAnime = true, format = "MOVIE"),
                SeasonEdge("SOURCE", 4, isAnime = false, format = "MANGA"),
                SeasonEdge("SIDE_STORY", 5, isAnime = true, format = "TV"),
                SeasonEdge("PREQUEL", 2, isAnime = true, format = "TV")
            )
        )
    )

    @Test
    fun unknownStartGoesLast() =
        assertEquals(listOf(1, 2), orderSeasons(listOf(link(2, null), link(1, 2020_01_01))).map { it.card.id })

    @Test
    fun startKeys() {
        assertEquals(2017_10_03, startDateKey(2017, 10, 3))
        assertEquals(2017_01_01, startDateKey(2017, null, null))
        assertEquals(null, startDateKey(null, 5, 5))
    }
}
