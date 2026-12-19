package io.github.youssefabdelkawy.anilistunofficial.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CountdownTest {
    @Test
    fun daysAndHours() = assertEquals("2d 4h", formatCountdown(2 * 86_400L + 4 * 3_600L + 59))

    @Test
    fun hoursAndMinutes() = assertEquals("3h 15m", formatCountdown(3 * 3_600L + 15 * 60L))

    @Test
    fun minutesOnly() = assertEquals("12m", formatCountdown(12 * 60L + 30))

    @Test
    fun underOneMinute() = assertEquals("<1m", formatCountdown(45))

    @Test
    fun alreadyAired() = assertEquals("Aired", formatCountdown(0))

    @Test
    fun partsOfTheTimeLeft() =
        assertEquals(CountdownParts(2, 4, 15, 9), countdownParts(2 * 86_400L + 4 * 3_600L + 15 * 60L + 9))

    @Test
    fun partsUnderAnHour() = assertEquals(CountdownParts(0, 0, 2, 5), countdownParts(125))

    @Test
    fun partsOfTimePassedAreZero() = assertEquals(CountdownParts(0, 0, 0, 0), countdownParts(-30))

    @Test
    fun headlineForAComingEpisode() = assertEquals(
        "Episode 12 airs in",
        countdownHeadline(Show(1, "Show", null, 12, AiringStatus.AIRING, NextEpisode(12, 2_000)), 1_000)
    )

    @Test
    fun noHeadlineOnceItAired() =
        assertNull(countdownHeadline(Show(1, "Show", null, 12, AiringStatus.AIRING, NextEpisode(12, 1_000)), 1_000))

    @Test
    fun noHeadlineWithoutADate() =
        assertNull(countdownHeadline(Show(1, "Show", null, 12, AiringStatus.FINISHED, null), 1_000))
}
