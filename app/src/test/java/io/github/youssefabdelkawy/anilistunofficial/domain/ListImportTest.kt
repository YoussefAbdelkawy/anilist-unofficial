package io.github.youssefabdelkawy.anilistunofficial.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ListImportTest {
    @Test
    fun `reads MyAnimeList statuses as text and as numbers`() {
        assertEquals(ImportStatus.WATCHING, malStatus("Watching"))
        assertEquals(ImportStatus.COMPLETED, malStatus("2"))
        assertEquals(ImportStatus.ON_HOLD, malStatus("On-Hold"))
        assertEquals(ImportStatus.DROPPED, malStatus(" dropped "))
        assertEquals(ImportStatus.PLANNING, malStatus("Plan to Watch"))
        assertNull(malStatus("Reading"))
        assertNull(malStatus(null))
    }

    @Test
    fun `a show being rewatched goes on the Rewatching list`() {
        assertEquals(ImportStatus.REWATCHING, malStatus("Completed", rewatching = true))
        assertEquals(ImportStatus.REWATCHING, malStatus("Watching", rewatching = true))
        assertEquals(ImportStatus.DROPPED, malStatus("Dropped", rewatching = true))
    }

    @Test
    fun `scores move from out of 10 to out of 100 and 0 means no score`() {
        assertEquals(80, malScore("8"))
        assertEquals(100, malScore("10"))
        assertNull(malScore("0"))
        assertNull(malScore("11"))
        assertNull(malScore(""))
    }

    @Test
    fun `dates keep known parts and drop empty ones`() {
        assertEquals(ImportDate(2024, 4, 7), malDate("2024-04-07"))
        assertEquals(ImportDate(2024, 4, null), malDate("2024-04-00"))
        assertNull(malDate("0000-00-00"))
        assertNull(malDate("yesterday"))
        assertNull(malDate(null))
    }

    @Test
    fun `plan sorts shows into new, already on the list and not found`() {
        val new = ImportEntry(1, "New", ImportStatus.COMPLETED)
        val owned = ImportEntry(2, "Owned", ImportStatus.WATCHING)
        val missing = ImportEntry(3, "Missing", ImportStatus.PLANNING)
        val plan = planImport(listOf(new, owned, missing, new), mapOf(1 to 101, 2 to 102), onMyList = setOf(102))
        assertEquals(listOf(ImportMatch(101, new)), plan.toAdd)
        assertEquals(listOf(owned), plan.alreadyOnList)
        assertEquals(listOf(missing), plan.notFound)
        assertEquals(3, plan.total)
    }

    @Test
    fun `two MyAnimeList ids linked to the same AniList show are added once`() {
        val first = ImportEntry(1, "Part 1", ImportStatus.COMPLETED)
        val second = ImportEntry(2, "Part 2", ImportStatus.COMPLETED)
        val plan = planImport(listOf(first, second), mapOf(1 to 101, 2 to 101), onMyList = emptySet())
        assertEquals(listOf(ImportMatch(101, first)), plan.toAdd)
        assertEquals(listOf(second), plan.alreadyOnList)
    }

    @Test
    fun `reads Kitsu statuses and scores`() {
        assertEquals(ImportStatus.WATCHING, kitsuStatus("current"))
        assertEquals(ImportStatus.PLANNING, kitsuStatus("planned"))
        assertEquals(ImportStatus.ON_HOLD, kitsuStatus("on_hold"))
        assertEquals(ImportStatus.REWATCHING, kitsuStatus("completed", rewatching = true))
        assertNull(kitsuStatus("watching"))
        assertEquals(90, kitsuScore(18))
        assertNull(kitsuScore(null))
    }

    @Test
    fun `reads MyAnimeList API statuses`() {
        assertEquals(ImportStatus.ON_HOLD, malStatus("on_hold"))
        assertEquals(ImportStatus.PLANNING, malStatus("plan_to_watch"))
    }

    @Test
    fun `dates can be short or carry a time`() {
        assertEquals(ImportDate(2024, 4, null), malDate("2024-04"))
        assertEquals(ImportDate(2024, null, null), malDate("2024"))
        assertEquals(ImportDate(2017, 9, 15), malDate("2017-09-15T16:07:56.861Z"))
    }

    @Test
    fun `shows that come with an AniList id skip the MyAnimeList lookup`() {
        val kitsuOnly = ImportEntry(malId = null, title = "Kitsu", status = ImportStatus.WATCHING, aniListId = 500)
        val both = ImportEntry(malId = 7, title = "Both", status = ImportStatus.WATCHING, aniListId = 501)
        val plan = planImport(listOf(kitsuOnly, both, kitsuOnly), mapOf(7 to 999), onMyList = emptySet())
        assertEquals(listOf(ImportMatch(500, kitsuOnly), ImportMatch(501, both)), plan.toAdd)
    }

    @Test
    fun `time label rounds up to whole minutes`() {
        assertEquals("under a minute", importTimeLabel(10))
        assertEquals("about a minute", importTimeLabel(30))
        assertEquals("about 10 minutes", importTimeLabel(300))
    }
}
