package com.charnagea.cwpractice.ui

import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Draws a Morse pattern: a dot for each dit, a bar three times as long for each dah. */
@Composable
fun MorsePattern(
    pattern: String,
    modifier: Modifier = Modifier,
    unit: Dp = 8.dp,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(unit * 0.8f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (c in pattern) {
            val width = if (c == '-') unit * 3 else unit
            Box(
                Modifier
                    .size(width = width, height = unit)
                    .clip(RoundedCornerShape(50))
                    .background(color),
            )
        }
    }
}

/** How a pattern sounds: ".-" → "di-dah", "..." → "di-di-dit". */
fun phonetic(pattern: String): String =
    pattern.mapIndexed { i, c ->
        when {
            c == '-' -> "dah"
            i == pattern.lastIndex -> "dit"
            else -> "di"
        }
    }.joinToString("-")

/**
 * A big touch pad that reports press and release with the touch's own timestamps,
 * so the key timing is as accurate as the screen allows. Sliding off the pad
 * doesn't release it; lifting the finger does.
 */
@Composable
fun KeyPad(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    hint: String? = null,
    onPress: (down: Boolean, atUptimeMs: Long) -> Unit,
) {
    val currentOnPress by rememberUpdatedState(onPress)
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(
        targetValue = if (active) colors.primary else colors.surfaceVariant,
        animationSpec = tween(durationMillis = 40),
        label = "pad",
    )
    val textColor = if (active) colors.onPrimary else colors.onSurfaceVariant
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(background)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val first = awaitFirstDown(requireUnconsumed = false)
                    first.consume()
                    currentOnPress(true, first.uptimeMillis)
                    var upAt: Long? = null
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == first.id } ?: break
                            change.consume()
                            if (!change.pressed) {
                                upAt = change.uptimeMillis
                                break
                            }
                        }
                    } finally {
                        currentOnPress(false, upAt ?: SystemClock.uptimeMillis())
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                color = textColor,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
            )
            if (hint != null) {
                Text(hint, color = textColor.copy(alpha = 0.7f), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
