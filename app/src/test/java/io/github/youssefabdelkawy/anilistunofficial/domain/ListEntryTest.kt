package io.github.youssefabdelkawy.anilistunofficial.domain

import io.github.youssefabdelkawy.anilistunofficial.data.local.toEntity
import io.github.youssefabdelkawy.anilistunofficial.data.local.toListEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ListEntryTest {
    private fun entry(
        id: Int,
        title: String = "Show $id",
        airingAt: Long? = null,
        total: Int? = 12,
        progress: Int = 3,
        list: MyList = MyList.WATCHING
    ) = ListEntry(
        show =
        Show(
            id = id,
            title = title,
            coverUrl = null,
            totalEpisodes = total,
            status = if (airingAt != null) AiringStatus.AIRING else AiringStatus.FINISHED,
            nextEpisode = airingAt?.let { NextEpisode(4, it) }
        ),
        list = list,
        progress = progress
    )

    @Test
    fun soonestEpisodeFirstAndShowsWithoutADateLast() {
        val sorted =
            listOf(
                entry(1, title = "beta"),
                entry(2, airingAt = 3_000),
                entry(3, title = "Alpha"),
                entry(4, airingAt = 1_000)
            ).sortedBySoonestEpisode()
        assertEquals(listOf(4, 2, 3, 1), sorted.map { it.show.id })
    }

    @Test
    fun progressWithEpisodeCount() = assertEquals("Seen 3 of 12", progressLine(entry(1)))

    @Test
    fun progressWithoutEpisodeCount() = assertEquals("Seen 3", progressLine(entry(1, total = null)))

    @Test
    fun planningShowsLength() = assertEquals("12 episodes", progressLine(entry(1, list = MyList.PLANNING)))

    @Test
    fun planningWithUnknownLength() = assertNull(progressLine(entry(1, total = null, list = MyList.PLANNING)))

    @Test
    fun savedEntryReadsBackTheSame() {
        val original = entry(7, airingAt = 1_234, progress = 9)
        assertEquals(original, original.toEntity().toListEntry())
        val finished = entry(8, total = null, list = MyList.PLANNING)
        assertEquals(finished, finished.toEntity().toListEntry())
    }

    @Test
    fun unknownSavedListIsSkipped() = assertNull(entry(1).toEntity().copy(list = "PAUSED").toListEntry())
}
