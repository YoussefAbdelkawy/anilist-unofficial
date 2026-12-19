package io.github.youssefabdelkawy.anilistunofficial.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EpisodeAlertTest {
    private val now = 1_000_000L

    @Test
    fun firstCheckOnlySetsTheStartingPoint() = assertNull(checkWindowStart(null, now))

    @Test
    fun checkOverlapsThePreviousOne() =
        assertEquals(now - 3_600 - CHECK_OVERLAP_SECONDS, checkWindowStart(now - 3_600, now))

    @Test
    fun longGapLooksBackAtMostTwoDays() =
        assertEquals(now - MAX_LOOKBACK_SECONDS, checkWindowStart(now - 7 * 86_400, now))

    @Test
    fun alertTextForOneEpisode() = assertEquals("Episode 8 is out", alertText(EpisodeAlert(1, "Frieren", 8, 8)))

    @Test
    fun alertTextForTwoEpisodes() =
        assertEquals("Episodes 7 and 8 are out", alertText(EpisodeAlert(1, "Frieren", 7, 8)))

    @Test
    fun alertTextForSeveralEpisodes() =
        assertEquals("Episodes 6 to 8 are out", alertText(EpisodeAlert(1, "Frieren", 6, 8)))

    @Test
    fun alertTextForBinge() = assertEquals(
        "3 new episodes are ready to binge (episodes 4 to 6)",
        alertText(EpisodeAlert(1, "Dandadan", 4, 6, AlertKind.BINGE, 3))
    )

    @Test
    fun alertTextForFinalEpisodeOnly() = assertEquals(
        "The final episode (12) is out",
        alertText(EpisodeAlert(1, "Frieren", 12, 12, AlertKind.SEASON_END, 1))
    )

    @Test
    fun alertTextForSeasonEndWithEpisodesToBinge() = assertEquals(
        "The season is over: 4 new episodes to binge (episodes 9 to 12)",
        alertText(EpisodeAlert(1, "Frieren", 9, 12, AlertKind.SEASON_END, 4))
    )
}
