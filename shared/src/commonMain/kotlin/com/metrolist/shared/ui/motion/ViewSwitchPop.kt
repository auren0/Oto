package com.metrolist.shared.ui.motion

import androidx.compose.animation.core.animate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

private const val MIN_ALPHA = 0.4f

/**
 * The spring "pop" of list entries that change their look in place, such as a switch between list and grid. Read from
 * graphicsLayer only, so it costs no recomposition.
 */
class ViewSwitchPop internal constructor(
    internal var key: Any?,
) {
    var progress by mutableFloatStateOf(1f)
        internal set
}

@Composable
fun rememberViewSwitchPop(
    key: Any?,
    motion: UiMotion,
): ViewSwitchPop {
    val state = remember { ViewSwitchPop(key) }
    if (state.key != key) {
        // Written before the first draw of the new look, so it never shows at full size for a frame.
        state.key = key
        state.progress = if (motion.enabled) 0f else 1f
    }
    LaunchedEffect(key, motion.enabled) {
        if (state.progress < 1f) {
            animate(state.progress, 1f, animationSpec = motion.popBounce) { value, _ -> state.progress = value }
        }
    }
    return state
}

/** Grows the entry back from [UiMotionDefaults.POP_SCALE], overshooting a little before it settles. */
fun Modifier.viewSwitchPop(pop: ViewSwitchPop): Modifier =
    graphicsLayer {
        val progress = pop.progress
        if (progress != 1f) {
            val scale = UiMotionDefaults.POP_SCALE + (1f - UiMotionDefaults.POP_SCALE) * progress
            scaleX = scale
            scaleY = scale
            alpha = (MIN_ALPHA + (1f - MIN_ALPHA) * progress).coerceIn(0f, 1f)
        }
    }
