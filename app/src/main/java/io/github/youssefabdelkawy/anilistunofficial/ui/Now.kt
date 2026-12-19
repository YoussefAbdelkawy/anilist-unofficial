package io.github.youssefabdelkawy.anilistunofficial.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay

/** The current time in seconds, updated at the start of every minute while the screen is shown. */
@Composable
fun rememberNowEpochSeconds(): Long {
    val now by produceState(initialValue = System.currentTimeMillis() / 1000) {
        while (true) {
            delay(60_000 - System.currentTimeMillis() % 60_000)
            value = System.currentTimeMillis() / 1000
        }
    }
    return now
}

/** The current time in seconds, updated every second while the screen is shown. For live clocks. */
@Composable
fun rememberNowEverySecond(): Long {
    val now by produceState(initialValue = System.currentTimeMillis() / 1000) {
        while (true) {
            delay(1_000 - System.currentTimeMillis() % 1_000)
            value = System.currentTimeMillis() / 1000
        }
    }
    return now
}
