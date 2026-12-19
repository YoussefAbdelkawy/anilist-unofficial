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

    @Test
    fun descriptionKeepsFormattingAndTakesOutTheSource() = assertEquals(
        Description("A <i>quiet</i> town.<br><br>Something happens.<br>Then more.", source = "Crunchyroll"),
        parseDescription(
            "A <i>quiet</i> town.<br><br>\n<br>Something happens.<br>\nThen more.<br><br>\n(Source: Crunchyroll)"
        )
    )

    @Test
    fun sourceInItalicsOnTheLastLine() = assertEquals(
        Description("Story.", source = "AniList"),
        parseDescription("Story.<br><i>(Source: AniList)</i><br>")
    )

    @Test
    fun writtenByCountsAsTheSource() = assertEquals(
        Description("Story.", source = "MAL Rewrite"),
        parseDescription("Story.\n\n[Written by MAL Rewrite]")
    )

    @Test
    fun descriptionWithoutSource() =
        assertEquals(Description("Just a story.", source = null), parseDescription("Just a story."))

    @Test
    fun descriptionThatIsOnlyASourceIsNull() = assertNull(parseDescription("(Source: AniList)"))

    @Test
    fun trailerLinks() {
        assertEquals(
            Trailer("https://www.youtube.com/watch?v=abc", "https://i.ytimg.com/vi/abc/hqdefault.jpg"),
            trailerOf("youtube", "abc", null)
        )
        assertEquals(Trailer("https://www.dailymotion.com/video/x1", "t"), trailerOf("dailymotion", "x1", "t"))
        assertNull(trailerOf("vimeo", "1", null))
        assertNull(trailerOf("youtube", null, null))
    }

    @Test
    fun relationsComeSourceFirstThenInStoryOrder() {
        fun related(id: Int, type: String) =
            type to RelatedMedia(MediaCard(id, "M$id", null, true, ""), relationLabel(type), null, null)
        val sorted =
            sortRelations(
                listOf(related(1, "SEQUEL"), related(2, "CHARACTER"), related(3, "SOURCE"), related(4, "PREQUEL"))
            )
        assertEquals(listOf(3, 4, 1, 2), sorted.map { it.media.id })
        assertEquals(listOf("Source", "Prequel", "Sequel", "Shared characters"), sorted.map { it.relation })
    }

    @Test
    fun statusLabels() {
        assertEquals("Finished", releaseStatusLabel("FINISHED"))
        assertNull(releaseStatusLabel(null))
    }

    @Test
    fun staffCreditedTwiceIsOneCard() {
        val director = Person(1, "A", null, "")
        val writer = Person(2, "B", null, "")
        assertEquals(
            listOf(StaffMember(director, "Director, Storyboard (ep 1)"), StaffMember(writer, "Script")),
            mergeStaffRoles(
                listOf(
                    StaffMember(director, "Director"),
                    StaffMember(writer, "Script"),
                    StaffMember(director, "Storyboard (ep 1)")
                )
            )
        )
    }

    @Test
    fun characterRoles() {
        assertEquals("Main", characterRoleLabel("MAIN"))
        assertEquals("", characterRoleLabel(null))
    }
}
