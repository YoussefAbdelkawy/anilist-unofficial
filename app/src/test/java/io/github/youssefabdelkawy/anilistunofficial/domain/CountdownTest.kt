package io.github.youssefabdelkawy.anilistunofficial.domain

import org.junit.Assert.assertEquals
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
}
