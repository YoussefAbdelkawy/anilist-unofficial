package io.github.youssefabdelkawy.anilistunofficial.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class NextEpisodeLineTest {
    private val now = 1_800_000_000L

    private fun show(status: AiringStatus, next: NextEpisode? = null, total: Int? = 12) = Show(
        id = 1,
        title = "Test",
        coverUrl = null,
        totalEpisodes = total,
        status = status,
        nextEpisode = next
    )

    @Test
    fun upcomingEpisode() = assertEquals(
        "Episode 7 in 2d 4h",
        nextEpisodeLine(show(AiringStatus.AIRING, NextEpisode(7, now + 2 * 86_400 + 4 * 3_600 + 30)), now)
    )

    @Test
    fun countdownTicksDownAsTimePasses() {
        val airing = show(AiringStatus.AIRING, NextEpisode(7, now + 3_600))
        assertEquals("Episode 7 in 1h 0m", nextEpisodeLine(airing, now))
        assertEquals("Episode 7 in 59m", nextEpisodeLine(airing, now + 60))
        assertEquals("Episode 7 in <1m", nextEpisodeLine(airing, now + 3_570))
    }

    @Test
    fun episodeTimeHasPassed() = assertEquals(
        "Episode 7 has aired",
        nextEpisodeLine(show(AiringStatus.AIRING, NextEpisode(7, now)), now)
    )

    @Test
    fun finishedWithEpisodeCount() =
        assertEquals("Finished airing (12 episodes)", nextEpisodeLine(show(AiringStatus.FINISHED), now))

    @Test
    fun finishedWithoutEpisodeCount() =
        assertEquals("Finished airing", nextEpisodeLine(show(AiringStatus.FINISHED, total = null), now))

    @Test
    fun airingButNoDateYet() =
        assertEquals("Next episode not scheduled yet", nextEpisodeLine(show(AiringStatus.AIRING), now))

    @Test
    fun notYetReleased() = assertEquals("Not scheduled yet", nextEpisodeLine(show(AiringStatus.NOT_YET_RELEASED), now))
}
