package com.metrolist.shared.ui.selection

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.metrolist.shared.ui.motion.UiMotion
import com.metrolist.shared.ui.motion.UiMotionDefaults

private const val BAR_SHIFT_DIVISOR = 3

/**
 * Swaps a screen's top bar with the selection bar. The incoming bar drops in from above while it fades in, the
 * outgoing one fades out, and the height between the two bars follows smoothly.
 */
internal fun selectionBarTransition(motion: UiMotion): ContentTransform {
    if (!motion.enabled) return EnterTransition.None togetherWith ExitTransition.None
    val enter =
        fadeIn(motion.spec<Float>(UiMotionDefaults.STANDARD_MILLIS)) +
            slideInVertically(motion.spec<IntOffset>(UiMotionDefaults.STANDARD_MILLIS)) { -it / BAR_SHIFT_DIVISOR }
    val exit =
        fadeOut(motion.spec<Float>(UiMotionDefaults.QUICK_MILLIS, UiMotionDefaults.Leave)) +
            slideOutVertically(motion.spec<IntOffset>(UiMotionDefaults.QUICK_MILLIS, UiMotionDefaults.Leave)) { -it / BAR_SHIFT_DIVISOR }
    return ContentTransform(
        targetContentEnter = enter,
        initialContentExit = exit,
        sizeTransform = SizeTransform(clip = true) { _, _ -> motion.spec<IntSize>(UiMotionDefaults.SLOW_MILLIS) },
    )
}

/** Enter and exit of a checkbox that appears at the end of a row when selection starts, and goes when it ends. */
internal val UiMotion.checkboxIn: EnterTransition
    get() =
        if (enabled) {
            fadeIn(spec(UiMotionDefaults.STANDARD_MILLIS)) +
                expandHorizontally(spec(UiMotionDefaults.STANDARD_MILLIS))
        } else {
            EnterTransition.None
        }

internal val UiMotion.checkboxOut: ExitTransition
    get() =
        if (enabled) {
            fadeOut(spec(UiMotionDefaults.QUICK_MILLIS, UiMotionDefaults.Leave)) +
                shrinkHorizontally(spec(UiMotionDefaults.STANDARD_MILLIS))
        } else {
            ExitTransition.None
        }
