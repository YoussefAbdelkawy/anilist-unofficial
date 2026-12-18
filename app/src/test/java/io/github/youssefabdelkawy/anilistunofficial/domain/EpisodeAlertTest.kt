package io.github.youssefabdelkawy.anilistunofficial.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EpisodeAlertTest {
    private val now = 1_000_000L

    private fun aired(mediaId: Int, episode: Int, airingAt: Long = now - 60, title: String = "Show $mediaId") =
        AiredEpisode(mediaId = mediaId, title = title, episode = episode, airingAtEpochSeconds = airingAt)

    @Test
    fun firstCheckOnlySetsTheStartingPoint() = assertNull(checkWindowStart(null, now))

    @Test
    fun checkOverlapsThePreviousOne() =
        assertEquals(now - 3_600 - CHECK_OVERLAP_SECONDS, checkWindowStart(now - 3_600, now))

    @Test
    fun longGapLooksBackAtMostTwoDays() =
        assertEquals(now - MAX_LOOKBACK_SECONDS, checkWindowStart(now - 7 * 86_400, now))

    @Test
    fun newEpisodeIsAnnounced() {
        val alerts = newEpisodeAlerts(listOf(aired(1, 8, title = "Frieren")), lastNotified = mapOf(1 to 7))
        assertEquals(listOf(EpisodeAlert(1, "Frieren", 8, 8)), alerts)
    }

    @Test
    fun alreadyAnnouncedEpisodeIsNotSentTwice() =
        assertTrue(newEpisodeAlerts(listOf(aired(1, 8)), lastNotified = mapOf(1 to 8)).isEmpty())

    @Test
    fun showNeverAnnouncedBeforeIsAnnounced() =
        assertEquals(listOf(EpisodeAlert(1, "Show 1", 3, 3)), newEpisodeAlerts(listOf(aired(1, 3)), emptyMap()))

    @Test
    fun doubleEpisodeBecomesOneAlert() {
        val alerts = newEpisodeAlerts(listOf(aired(1, 7), aired(1, 8)), lastNotified = mapOf(1 to 6))
        assertEquals(listOf(EpisodeAlert(1, "Show 1", 7, 8)), alerts)
    }

    @Test
    fun onlyEpisodesNewerThanTheLastAlertCount() {
        val alerts = newEpisodeAlerts(listOf(aired(1, 7), aired(1, 8)), lastNotified = mapOf(1 to 7))
        assertEquals(listOf(EpisodeAlert(1, "Show 1", 8, 8)), alerts)
    }

    @Test
    fun oneAlertPerShowInAiringOrder() {
        val alerts =
            newEpisodeAlerts(
                listOf(aired(2, 5, airingAt = now - 100), aired(1, 3, airingAt = now - 900)),
                lastNotified = emptyMap()
            )
        assertEquals(listOf(1, 2), alerts.map { it.mediaId })
    }

    @Test
    fun alertTextForOneEpisode() = assertEquals("Episode 8 is out", alertText(EpisodeAlert(1, "Frieren", 8, 8)))

    @Test
    fun alertTextForTwoEpisodes() =
        assertEquals("Episodes 7 and 8 are out", alertText(EpisodeAlert(1, "Frieren", 7, 8)))

    @Test
    fun alertTextForSeveralEpisodes() =
        assertEquals("Episodes 6 to 8 are out", alertText(EpisodeAlert(1, "Frieren", 6, 8)))
}
