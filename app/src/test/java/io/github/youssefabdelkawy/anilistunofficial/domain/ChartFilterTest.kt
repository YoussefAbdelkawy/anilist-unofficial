package io.github.youssefabdelkawy.anilistunofficial.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartFilterTest {
    private fun chartShow(id: Int, format: String?, vararg genres: String) = ChartShow(
        Show(id, "Show $id", null, null, AiringStatus.AIRING, null),
        format = format,
        studio = null,
        genres = genres.toList()
    )

    private val tvAction = chartShow(1, "TV", "Action", "Fantasy")
    private val movieRomance = chartShow(2, "Movie", "Romance")
    private val onaAction = chartShow(3, "ONA", "Action")
    private val noFormat = chartShow(4, null, "Drama")
    private val shows = listOf(tvAction, movieRomance, onaAction, noFormat)

    @Test
    fun emptyFilterMatchesEverything() {
        val filter = ChartFilter()
        assertFalse(filter.isActive)
        assertEquals(shows, shows.filter(filter::matches))
    }

    @Test
    fun formatsMatchAnyPicked() {
        val filter = ChartFilter().toggleFormat("TV").toggleFormat("ONA")
        assertEquals(listOf(tvAction, onaAction), shows.filter(filter::matches))
    }

    @Test
    fun togglingTwiceRemovesFormat() {
        assertEquals(ChartFilter(), ChartFilter().toggleFormat("TV").toggleFormat("TV"))
    }

    @Test
    fun genreAndFormatBothApply() {
        val filter = ChartFilter(formats = setOf("TV"), genre = "Action")
        assertTrue(filter.isActive)
        assertEquals(listOf(tvAction), shows.filter(filter::matches))
    }

    @Test
    fun showWithoutFormatOnlyMatchesWhenNoFormatPicked() {
        assertFalse(ChartFilter(formats = setOf("TV")).matches(noFormat))
        assertTrue(ChartFilter(genre = "Drama").matches(noFormat))
    }

    @Test
    fun formatsInChipOrder() {
        val extra = chartShow(5, "Weird", "Action")
        assertEquals(listOf("TV", "ONA", "Movie", "Weird"), formatsIn(shows + extra))
    }

    @Test
    fun genresAToZWithoutRepeats() {
        assertEquals(listOf("Action", "Drama", "Fantasy", "Romance"), genresIn(shows))
    }
}
