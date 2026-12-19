package io.github.youssefabdelkawy.anilistunofficial.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeasonTest {
    @Test
    fun monthsMapToSeasons() {
        assertEquals(Season(SeasonName.WINTER, 2027), Season.of(2027, 1))
        assertEquals(Season(SeasonName.WINTER, 2027), Season.of(2027, 3))
        assertEquals(Season(SeasonName.SPRING, 2027), Season.of(2027, 4))
        assertEquals(Season(SeasonName.SUMMER, 2027), Season.of(2027, 9))
        assertEquals(Season(SeasonName.FALL, 2026), Season.of(2026, 12))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsBadMonth() {
        Season.of(2026, 13)
    }

    @Test
    fun nextWrapsIntoNewYear() {
        assertEquals(Season(SeasonName.WINTER, 2027), Season(SeasonName.FALL, 2026).next())
        assertEquals(Season(SeasonName.SUMMER, 2026), Season(SeasonName.SPRING, 2026).next())
    }

    @Test
    fun previousWrapsIntoLastYear() {
        assertEquals(Season(SeasonName.FALL, 2025), Season(SeasonName.WINTER, 2026).previous())
        assertEquals(Season(SeasonName.SPRING, 2026), Season(SeasonName.SUMMER, 2026).previous())
    }

    @Test
    fun label() = assertEquals("Fall 2026", Season(SeasonName.FALL, 2026).label)

    @Test
    fun key() = assertEquals("WINTER-2027", Season(SeasonName.WINTER, 2027).key)

    @Test
    fun cacheFreshness() {
        val now = 1_800_000_000L
        assertFalse(isSeasonCacheFresh(null, now))
        assertTrue(isSeasonCacheFresh(now - 60, now))
        assertTrue(isSeasonCacheFresh(now - SEASON_CACHE_MAX_AGE_SECONDS + 1, now))
        assertFalse(isSeasonCacheFresh(now - SEASON_CACHE_MAX_AGE_SECONDS, now))
        // A save time in the future means the phone's clock changed: download again to be safe.
        assertFalse(isSeasonCacheFresh(now + 3600, now))
    }

    @Test
    fun formatLabels() {
        assertEquals("TV Short", formatLabel("TV_SHORT"))
        assertEquals("Movie", formatLabel("MOVIE"))
        assertEquals("ONA", formatLabel("ONA"))
        assertNull(formatLabel(null))
        assertNull(formatLabel("UNKNOWN__"))
    }
}
