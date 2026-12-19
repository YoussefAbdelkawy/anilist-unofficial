package io.github.youssefabdelkawy.anilistunofficial.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotifyModeTest {
    private val now = 1_000_000L

    private fun aired(mediaId: Int, episode: Int, airingAt: Long = now - 60, title: String = "Show $mediaId") =
        AiredEpisode(mediaId = mediaId, title = title, episode = episode, airingAtEpochSeconds = airingAt)

    private fun show(
        mediaId: Int = 1,
        setting: AlertSetting = AlertSetting(),
        progress: AlertProgress = AlertProgress(),
        totalEpisodes: Int? = 12,
        status: AiringStatus = AiringStatus.AIRING
    ) = FollowedShow(mediaId, "Show $mediaId", totalEpisodes, status, setting, progress)

    private val everyThree = AlertSetting(NotifyMode.EVERY_N, everyN = 3)
    private val seasonEnd = AlertSetting(NotifyMode.SEASON_END)

    // Every episode

    @Test
    fun everyEpisodeAnnouncesANewEpisode() {
        val plan = planAlerts(listOf(show(progress = AlertProgress(7))), listOf(aired(1, 8, title = "Frieren")))
        assertEquals(listOf(EpisodeAlert(1, "Frieren", 8, 8)), plan.alerts)
        assertEquals(mapOf(1 to AlertProgress(8)), plan.progress)
    }

    @Test
    fun episodeSeenBeforeIsNotSentTwice() {
        // The checks overlap, so the same episode comes back in the next check.
        val plan = planAlerts(listOf(show(progress = AlertProgress(8))), listOf(aired(1, 8)))
        assertTrue(plan.alerts.isEmpty())
        assertTrue(plan.progress.isEmpty())
    }

    @Test
    fun showNeverSeenBeforeIsAnnounced() = assertEquals(
        listOf(EpisodeAlert(1, "Show 1", 3, 3)),
        planAlerts(listOf(show()), listOf(aired(1, 3))).alerts
    )

    @Test
    fun doubleEpisodeBecomesOneAlert() = assertEquals(
        listOf(EpisodeAlert(1, "Show 1", 7, 8)),
        planAlerts(listOf(show(progress = AlertProgress(6))), listOf(aired(1, 7), aired(1, 8))).alerts
    )

    @Test
    fun onlyEpisodesNewerThanTheLastSeenCount() = assertEquals(
        listOf(EpisodeAlert(1, "Show 1", 8, 8)),
        planAlerts(listOf(show(progress = AlertProgress(7))), listOf(aired(1, 7), aired(1, 8))).alerts
    )

    @Test
    fun oneAlertPerShowInAiringOrder() {
        val plan =
            planAlerts(
                listOf(show(1), show(2)),
                listOf(aired(2, 5, airingAt = now - 100), aired(1, 3, airingAt = now - 900))
            )
        assertEquals(listOf(1, 2), plan.alerts.map { it.mediaId })
    }

    @Test
    fun episodesOfShowsNotFollowedAreIgnored() =
        assertTrue(planAlerts(listOf(show(1)), listOf(aired(2, 5))).alerts.isEmpty())

    // Every N

    @Test
    fun everyNWaitsUntilNEpisodesHaveAired() {
        val first = planAlerts(listOf(show(setting = everyThree, progress = AlertProgress(3))), listOf(aired(1, 4)))
        assertTrue(first.alerts.isEmpty())
        assertEquals(AlertProgress(4, pendingFirstEpisode = 4, pendingCount = 1), first.progress[1])

        val second =
            planAlerts(listOf(show(setting = everyThree, progress = first.progress.getValue(1))), listOf(aired(1, 5)))
        assertTrue(second.alerts.isEmpty())
        assertEquals(AlertProgress(5, pendingFirstEpisode = 4, pendingCount = 2), second.progress[1])

        val third =
            planAlerts(listOf(show(setting = everyThree, progress = second.progress.getValue(1))), listOf(aired(1, 6)))
        assertEquals(listOf(EpisodeAlert(1, "Show 1", 4, 6, AlertKind.BINGE, 3)), third.alerts)
        assertEquals(AlertProgress(6), third.progress[1])
    }

    @Test
    fun everyNCountsAnEpisodeSeenAgainOnlyOnce() {
        val waiting = AlertProgress(5, pendingFirstEpisode = 4, pendingCount = 2)
        val plan = planAlerts(listOf(show(setting = everyThree, progress = waiting)), listOf(aired(1, 5)))
        assertTrue(plan.alerts.isEmpty())
        assertTrue(plan.progress.isEmpty())
    }

    @Test
    fun everyNCountsADoubleEpisodeAsTwo() {
        val waiting = AlertProgress(4, pendingFirstEpisode = 4, pendingCount = 1)
        val plan = planAlerts(listOf(show(setting = everyThree, progress = waiting)), listOf(aired(1, 5), aired(1, 6)))
        assertEquals(listOf(EpisodeAlert(1, "Show 1", 4, 6, AlertKind.BINGE, 3)), plan.alerts)
    }

    @Test
    fun everyNAnnouncesMoreThanNWhenTheyAirTogether() {
        val plan = planAlerts(listOf(show(setting = everyThree)), (1..4).map { aired(1, it) })
        assertEquals(listOf(EpisodeAlert(1, "Show 1", 1, 4, AlertKind.BINGE, 4)), plan.alerts)
    }

    @Test
    fun loweringNFiresAtTheNextCheck() {
        val waiting = AlertProgress(5, pendingFirstEpisode = 4, pendingCount = 2)
        val plan =
            planAlerts(
                listOf(show(setting = AlertSetting(NotifyMode.EVERY_N, everyN = 2), progress = waiting)),
                emptyList()
            )
        assertEquals(listOf(EpisodeAlert(1, "Show 1", 4, 5, AlertKind.BINGE, 2)), plan.alerts)
    }

    @Test
    fun customNAboveTheEpisodeCountWaitsForTheWholeShow() {
        // A default of "every 5" on a 3-episode show fires once all 3 have aired.
        val everyFive = AlertSetting(NotifyMode.EVERY_N, everyN = 5)
        val plan = planAlerts(listOf(show(setting = everyFive, totalEpisodes = 3)), (1..3).map { aired(1, it) })
        assertEquals(listOf(EpisodeAlert(1, "Show 1", 1, 3, AlertKind.BINGE, 3)), plan.alerts)
    }

    @Test
    fun customNIsKeptForAShowOfUnknownLength() {
        val everyTwenty = AlertSetting(NotifyMode.EVERY_N, everyN = 20)
        val plan = planAlerts(listOf(show(setting = everyTwenty, totalEpisodes = null)), (1..19).map { aired(1, it) })
        assertTrue(plan.alerts.isEmpty())
    }

    @Test
    fun episodeCountRanges() {
        assertEquals(2..12, episodeCountRange(12))
        assertEquals(2..MAX_EPISODE_COUNT, episodeCountRange(null))
        assertEquals(2..MAX_EPISODE_COUNT, episodeCountRange(1_100))
        assertEquals(2..2, episodeCountRange(1))
    }

    @Test
    fun everyNCountsEpisodesNotNumbers() {
        // AniList sometimes skips a number (a recap that isn't listed): two episodes aired, not three.
        val plan = planAlerts(listOf(show(setting = everyThree)), listOf(aired(1, 4), aired(1, 6)))
        assertTrue(plan.alerts.isEmpty())
        assertEquals(AlertProgress(6, pendingFirstEpisode = 4, pendingCount = 2), plan.progress[1])
    }

    // Season end

    @Test
    fun seasonEndWaitsForTheFinalEpisode() {
        val plan = planAlerts(listOf(show(setting = seasonEnd, progress = AlertProgress(10))), listOf(aired(1, 11)))
        assertTrue(plan.alerts.isEmpty())
        assertEquals(AlertProgress(11, pendingFirstEpisode = 11, pendingCount = 1), plan.progress[1])
    }

    @Test
    fun seasonEndAnnouncesTheFinalEpisode() {
        val waiting = AlertProgress(11, pendingFirstEpisode = 11, pendingCount = 1)
        val plan = planAlerts(listOf(show(setting = seasonEnd, progress = waiting)), listOf(aired(1, 12)))
        assertEquals(listOf(EpisodeAlert(1, "Show 1", 11, 12, AlertKind.SEASON_END, 2)), plan.alerts)
        assertEquals(AlertProgress(12), plan.progress[1])
    }

    @Test
    fun seasonEndWithUnknownLengthWaitsForFinished() {
        val airing = planAlerts(listOf(show(setting = seasonEnd, totalEpisodes = null)), listOf(aired(1, 30)))
        assertTrue(airing.alerts.isEmpty())

        val finished =
            planAlerts(
                listOf(
                    show(
                        setting = seasonEnd,
                        totalEpisodes = null,
                        status = AiringStatus.FINISHED,
                        progress = airing.progress.getValue(1)
                    )
                ),
                emptyList()
            )
        assertEquals(listOf(EpisodeAlert(1, "Show 1", 30, 30, AlertKind.SEASON_END, 1)), finished.alerts)
    }

    @Test
    fun seasonEndSaysNothingForAShowThatAlreadyFinished() {
        val plan =
            planAlerts(
                listOf(show(setting = seasonEnd, status = AiringStatus.FINISHED, progress = AlertProgress(12))),
                emptyList()
            )
        assertTrue(plan.alerts.isEmpty())
        assertTrue(plan.progress.isEmpty())
    }

    @Test
    fun seasonEndHandlesAFinalDoubleEpisode() {
        val plan =
            planAlerts(
                listOf(show(setting = seasonEnd, progress = AlertProgress(10))),
                listOf(aired(1, 11), aired(1, 12))
            )
        assertEquals(listOf(EpisodeAlert(1, "Show 1", 11, 12, AlertKind.SEASON_END, 2)), plan.alerts)
    }

    // Off, and switching modes

    @Test
    fun offSendsNothingButKeepsTrack() {
        val plan =
            planAlerts(
                listOf(show(setting = AlertSetting(NotifyMode.OFF), progress = AlertProgress(3))),
                listOf(aired(1, 4))
            )
        assertTrue(plan.alerts.isEmpty())
        assertEquals(AlertProgress(4), plan.progress[1])
    }

    @Test
    fun turningOffDropsEpisodesWaitingForABinge() {
        val waiting = AlertProgress(5, pendingFirstEpisode = 4, pendingCount = 2)
        val plan = planAlerts(listOf(show(setting = AlertSetting(NotifyMode.OFF), progress = waiting)), emptyList())
        assertTrue(plan.alerts.isEmpty())
        assertEquals(AlertProgress(5), plan.progress[1])
    }

    @Test
    fun switchingToEveryEpisodeAnnouncesOnlyTheNewEpisode() {
        val waiting = AlertProgress(5, pendingFirstEpisode = 4, pendingCount = 2)
        val plan = planAlerts(listOf(show(progress = waiting)), listOf(aired(1, 6)))
        assertEquals(listOf(EpisodeAlert(1, "Show 1", 6, 6)), plan.alerts)
        assertEquals(AlertProgress(6), plan.progress[1])
    }

    @Test
    fun turningOffThenBackOnDoesNotAnnounceOldEpisodes() {
        val off = planAlerts(listOf(show(setting = AlertSetting(NotifyMode.OFF))), listOf(aired(1, 4)))
        val on = planAlerts(listOf(show(progress = off.progress.getValue(1))), listOf(aired(1, 4), aired(1, 5)))
        assertEquals(listOf(EpisodeAlert(1, "Show 1", 5, 5)), on.alerts)
    }

    // Labels

    @Test
    fun labels() = assertEquals(
        listOf("Every episode", "Every 3 episodes", "When the season ends", "Off"),
        listOf(AlertSetting(), everyThree, seasonEnd, AlertSetting(NotifyMode.OFF)).map { modeLabel(it) }
    )

    @Test
    fun labelUsesTheCappedN() =
        assertEquals("Every 4 episodes", modeLabel(AlertSetting(NotifyMode.EVERY_N, everyN = 10), totalEpisodes = 4))
}
