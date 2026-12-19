package io.github.youssefabdelkawy.anilistunofficial.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.youssefabdelkawy.anilistunofficial.domain.countdownParts
import io.github.youssefabdelkawy.anilistunofficial.domain.formatCountdown

/** How big the flip clock is: [LARGE] for a show's page, [SMALL] for a row in a list. */
enum class FlipClockSize(val digitWidth: Dp, val digitHeight: Dp, val gap: Dp) {
    SMALL(digitWidth = 18.dp, digitHeight = 26.dp, gap = 2.dp),
    LARGE(digitWidth = 34.dp, digitHeight = 50.dp, gap = 3.dp)
}

/**
 * A live countdown to [airingAtEpochSeconds] in the style of an old flip clock: each digit is a card
 * split across the middle, and the top half flips down when it changes. Days only show when there's
 * at least one day left.
 */
@Composable
fun FlipCountdown(
    airingAtEpochSeconds: Long,
    modifier: Modifier = Modifier,
    size: FlipClockSize = FlipClockSize.LARGE,
    nowEpochSeconds: Long = rememberNowEverySecond()
) {
    val secondsLeft = airingAtEpochSeconds - nowEpochSeconds
    val parts = countdownParts(secondsLeft)
    val groups =
        buildList {
            if (parts.days > 0) add("DAYS" to parts.days.toString().padStart(2, '0'))
            add("HRS" to parts.hours.toString().padStart(2, '0'))
            add("MINS" to parts.minutes.toString().padStart(2, '0'))
            add("SECS" to parts.seconds.toString().padStart(2, '0'))
        }
    Row(
        // Screen readers get "2h 15m" once instead of every digit, every second.
        modifier = modifier.clearAndSetSemantics { contentDescription = formatCountdown(secondsLeft) },
        horizontalArrangement = Arrangement.spacedBy(if (size == FlipClockSize.LARGE) 12.dp else 6.dp),
        verticalAlignment = Alignment.Top
    ) {
        groups.forEach { (label, digits) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(horizontalArrangement = Arrangement.spacedBy(size.gap)) {
                    // Keyed by position from the right, so a days count going from 100 to 99 doesn't
                    // make every digit flip.
                    digits.forEachIndexed { index, digit ->
                        key(digits.length - index) { FlipDigit(digit, size) }
                    }
                }
                if (size == FlipClockSize.LARGE) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

/**
 * One digit card. When [digit] changes, the old top half folds down over the middle line, then the
 * new bottom half drops into place, like a split-flap display.
 */
@Composable
private fun FlipDigit(digit: Char, size: FlipClockSize) {
    var shown by remember { mutableStateOf(digit) }
    var previous by remember { mutableStateOf(digit) }
    val flip = remember { Animatable(0f) }

    LaunchedEffect(digit) {
        if (digit == shown) return@LaunchedEffect
        previous = shown
        shown = digit
        flip.snapTo(0f)
        flip.animateTo(90f, tween(FLIP_HALF_MILLIS, easing = FastOutLinearInEasing))
        flip.animateTo(180f, tween(FLIP_HALF_MILLIS, easing = LinearOutSlowInEasing))
        previous = digit
    }

    val angle = flip.value
    val corner = if (size == FlipClockSize.LARGE) 6.dp else 3.dp
    Column {
        Box {
            // Under the flap: the new top half, uncovered as the flap falls.
            HalfCard(shown, top = true, size = size, corner = corner)
            if (angle < 90f && previous != shown) {
                HalfCard(
                    previous,
                    top = true,
                    size = size,
                    corner = corner,
                    modifier =
                    Modifier.graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        rotationX = -angle
                        cameraDistance = CAMERA_DISTANCE * density
                    }
                )
            }
        }
        Spacer(Modifier.height(1.dp))
        Box {
            // The old bottom half stays until the new one lands on it.
            HalfCard(previous, top = false, size = size, corner = corner)
            if (angle >= 90f && previous != shown) {
                HalfCard(
                    shown,
                    top = false,
                    size = size,
                    corner = corner,
                    modifier =
                    Modifier.graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, 0f)
                        rotationX = 180f - angle
                        cameraDistance = CAMERA_DISTANCE * density
                    }
                )
            }
        }
    }
}

/** The top or bottom half of a digit card: the whole digit is drawn, and only its half shows. */
@Composable
private fun HalfCard(digit: Char, top: Boolean, size: FlipClockSize, corner: Dp, modifier: Modifier = Modifier) {
    val shape =
        if (top) {
            RoundedCornerShape(topStart = corner, topEnd = corner)
        } else {
            RoundedCornerShape(bottomStart = corner, bottomEnd = corner)
        }
    // The card has a fixed size, so the digit ignores the phone's font size setting to stay inside it.
    val fontSize = with(LocalDensity.current) { (size.digitHeight * DIGIT_TO_CARD).toSp() }
    Box(
        modifier
            .size(size.digitWidth, size.digitHeight / 2)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
            Modifier
                .fillMaxWidth()
                .wrapContentHeight(align = if (top) Alignment.Top else Alignment.Bottom, unbounded = true)
                .height(size.digitHeight)
        ) {
            Text(
                digit.toString(),
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize
            )
        }
    }
}

private const val FLIP_HALF_MILLIS = 220
private const val DIGIT_TO_CARD = 0.62f
private const val CAMERA_DISTANCE = 12f
