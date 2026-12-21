package com.metrolist.shared.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

private val AppearShift = 8.dp

/**
 * Fades an element in and lifts it a little the first time it enters the screen, after [delayMillis]. The state is
 * saved, so an element that scrolls out of a lazy list and back does not play again. Does nothing when animations are
 * off, and reads its progress from graphicsLayer only, so it costs no recomposition.
 */
@Composable
fun Modifier.appearOnEnter(
    motion: UiMotion = rememberUiMotion(),
    delayMillis: Int = 0,
): Modifier {
    var appeared by rememberSaveable { mutableStateOf(false) }
    if (!motion.enabled || appeared) return this
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(
            1f,
            tween(UiMotionDefaults.STANDARD_MILLIS, delayMillis.coerceAtLeast(0), UiMotionDefaults.Settle),
        )
        appeared = true
    }
    return graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * AppearShift.toPx()
    }
}
