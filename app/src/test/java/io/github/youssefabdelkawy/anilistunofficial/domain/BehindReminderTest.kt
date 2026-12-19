package io.github.youssefabdelkawy.anilistunofficial.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BehindReminderTest {
    private val on = BehindSetting(enabled = true, threshold = 3)

    private fun aired(episode: Int, mediaId: Int = 1) =
        AiredEpisode(mediaId, "Show $mediaId", episode, 1_000L + episode)

    private fun show(
        seen: Int,
        lastSeenEpisode: Int,
        mode: NotifyMode = NotifyMode.EVERY_EPISODE,
        mediaId: Int = 1,
        own: ShowBehind = ShowBehind.UseDefault,
        totalEpisodes: Int? = 12
    ) = FollowedShow(
        mediaId = mediaId,
        title = "Show $mediaId",
        totalEpisodes = totalEpisodes,
        status = AiringStatus.AIRING,
        setting = AlertSetting(mode, behind = own),
        progress = AlertProgress(lastSeenEpisode),
        seenEpisodes = seen
    )

    @Test
    fun remindsWhenANewEpisodeReachesTheThreshold() = assertEquals(
        listOf(BehindAlert(1, "Show 1", behind = 3, seen = 5, latestEpisode = 8)),
        behindAlerts(listOf(show(seen = 5, lastSeenEpisode = 7)), listOf(aired(8)), on)
    )

    @Test
    fun noReminderUnderTheThreshold() =
        assertTrue(behindAlerts(listOf(show(seen = 6, lastSeenEpisode = 7)), listOf(aired(8)), on).isEmpty())

    @Test
    fun remindsOnlyOnceWhileStillBehind() =
        assertTrue(behindAlerts(listOf(show(seen = 5, lastSeenEpisode = 8)), listOf(aired(9)), on).isEmpty())

    @Test
    fun remindsAgainAfterCatchingUpAndFallingBehind() = assertEquals(
        1,
        behindAlerts(listOf(show(seen = 7, lastSeenEpisode = 9)), listOf(aired(10)), on).size
    )

    @Test
    fun episodeSeenAgainDoesNotRemindTwice() =
        assertTrue(behindAlerts(listOf(show(seen = 5, lastSeenEpisode = 8)), listOf(aired(8)), on).isEmpty())

    @Test
    fun doubleEpisodeCanCrossTheThreshold() = assertEquals(
        listOf(BehindAlert(1, "Show 1", behind = 4, seen = 4, latestEpisode = 8)),
        behindAlerts(listOf(show(seen = 4, lastSeenEpisode = 6)), listOf(aired(7), aired(8)), on)
    )

    @Test
    fun showNewToTheCheckCountsFromItsFirstNewEpisode() {
        // Seen 2, episode 8 is the first the check sees: 5 behind before it, so it isn't a new crossing.
        assertTrue(behindAlerts(listOf(show(seen = 2, lastSeenEpisode = 0)), listOf(aired(8)), on).isEmpty())
        // Seen 5, episode 8 first seen: 2 behind before it, 3 after.
        assertEquals(1, behindAlerts(listOf(show(seen = 5, lastSeenEpisode = 0)), listOf(aired(8)), on).size)
    }

    @Test
    fun noReminderWhenTurnedOff() = assertTrue(
        behindAlerts(listOf(show(seen = 5, lastSeenEpisode = 7)), listOf(aired(8)), BehindSetting()).isEmpty()
    )

    @Test
    fun noReminderForShowsWithAlertsOff() = assertTrue(
        behindAlerts(listOf(show(seen = 5, lastSeenEpisode = 7, mode = NotifyMode.OFF)), listOf(aired(8)), on)
            .isEmpty()
    )

    @Test
    fun otherShowsEpisodesDoNotCount() = assertTrue(
        behindAlerts(listOf(show(seen = 5, lastSeenEpisode = 7)), listOf(aired(8, mediaId = 2)), on).isEmpty()
    )

    @Test
    fun showsOwnNumberWorksWithTheGeneralSettingOff() = assertEquals(
        1,
        behindAlerts(
            listOf(show(seen = 6, lastSeenEpisode = 7, own = ShowBehind.At(2))),
            listOf(aired(8)),
            BehindSetting()
        ).size
    )

    @Test
    fun showsOwnNumberReplacesTheGeneralOne() = assertTrue(
        // General says 3 behind, this show says 5: 3 behind isn't enough.
        behindAlerts(listOf(show(seen = 5, lastSeenEpisode = 7, own = ShowBehind.At(5))), listOf(aired(8)), on)
            .isEmpty()
    )

    @Test
    fun showTurnedOffGetsNoReminder() = assertTrue(
        behindAlerts(listOf(show(seen = 5, lastSeenEpisode = 7, own = ShowBehind.Off)), listOf(aired(8)), on)
            .isEmpty()
    )

    @Test
    fun thresholdAboveTheEpisodeCountIsLoweredToIt() = assertEquals(
        // A 4-episode show set to 10 behind reminds when all 4 are unwatched.
        listOf(BehindAlert(1, "Show 1", behind = 4, seen = 0, latestEpisode = 4)),
        behindAlerts(
            listOf(show(seen = 0, lastSeenEpisode = 3, own = ShowBehind.At(10), totalEpisodes = 4)),
            listOf(aired(4)),
            on
        )
    )

    @Test
    fun text() = assertEquals(
        "You're 3 episodes behind (seen 5 of 8)",
        behindText(BehindAlert(1, "Frieren", behind = 3, seen = 5, latestEpisode = 8))
    )

    @Test
    fun labels() {
        assertEquals("Off", behindLabel(BehindSetting()))
        assertEquals("At 3 episodes", behindLabel(on))
        assertEquals("Default (Off)", behindLabel(ShowBehind.UseDefault, BehindSetting()))
        assertEquals("At 5 episodes", behindLabel(ShowBehind.At(5), on))
    }
}
