package io.github.youssefabdelkawy.anilistunofficial.domain

import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ShowDetailsTest {
    @Test
    fun descriptionLosesTagsAndKeepsParagraphs() {
        val raw = "A <i>quiet</i> town.<br><br>\n<br>Tom &amp; Jerry&#039;s &quot;story&quot;.<br/>(Source: AniList)"
        assertEquals("A quiet town.\n\nTom & Jerry's \"story\".\n(Source: AniList)", cleanDescription(raw))
    }

    @Test
    fun blankDescriptionIsNull() {
        assertNull(cleanDescription(null))
        assertNull(cleanDescription("  "))
        assertNull(cleanDescription("<br>"))
    }

    @Test
    fun summaryUsesKnownParts() {
        assertEquals("TV · 12 episodes · 24 min", detailsSummary("TV", 12, 24))
        assertEquals("Movie · 1 episode", detailsSummary("Movie", 1, null))
        assertNull(detailsSummary(null, null, null))
    }

    @Test
    fun airTimeInGivenZone() {
        // 2026-12-27 08:30 UTC is 17:30 in Tokyo and 10:30 in Cairo.
        val epoch = 1_798_360_200L
        assertEquals("Sun 27 Dec, 17:30", formatAirTime(epoch, ZoneId.of("Asia/Tokyo")))
        assertEquals("Sun 27 Dec, 10:30", formatAirTime(epoch, ZoneId.of("Africa/Cairo")))
    }
}
