package com.metrolist.shared.ui.listentogether

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset
import com.metrolist.shared.ui.motion.UiMotion
import com.metrolist.shared.ui.motion.UiMotionDefaults

private const val FORM_SHIFT_DIVISOR = 10

/**
 * The Host and Join forms slide against each other: the new one comes in from the side of the tab that was pressed,
 * while the old one leaves towards the other side. The height follows on its own, without clipping the buttons.
 */
internal fun hostJoinFormTransition(
    motion: UiMotion,
    toJoin: Boolean,
): ContentTransform {
    if (!motion.enabled) return EnterTransition.None togetherWith ExitTransition.None
    val direction = if (toJoin) 1 else -1
    val enter =
        fadeIn(motion.spec<Float>(UiMotionDefaults.STANDARD_MILLIS)) +
            slideInHorizontally(motion.spec<IntOffset>(UiMotionDefaults.STANDARD_MILLIS)) { direction * it / FORM_SHIFT_DIVISOR }
    val exit =
        fadeOut(motion.spec<Float>(UiMotionDefaults.QUICK_MILLIS, UiMotionDefaults.Leave)) +
            slideOutHorizontally(
                motion.spec<IntOffset>(UiMotionDefaults.QUICK_MILLIS, UiMotionDefaults.Leave),
            ) { -direction * it / FORM_SHIFT_DIVISOR }
    return ContentTransform(
        targetContentEnter = enter,
        initialContentExit = exit,
        sizeTransform = SizeTransform(clip = false) { _, _ -> motion.spec(UiMotionDefaults.SLOW_MILLIS) },
    )
}
