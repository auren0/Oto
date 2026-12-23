package com.metrolist.desktop.ui.layouts

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import com.metrolist.shared.ui.motion.UiMotionDefaults
import com.metrolist.shared.ui.motion.rememberUiMotion

/*
 * The queue, lyrics and Device Connect panes push the content aside. All of them open and close with one duration and
 * curve, so that when one replaces another the content's edge travels in one direction instead of wobbling.
 */

@Composable
internal fun sidePaneEnter(): EnterTransition {
    val motion = rememberUiMotion()
    return expandHorizontally(motion.spec(UiMotionDefaults.SLOW_MILLIS), expandFrom = Alignment.End) +
        fadeIn(motion.itemFadeIn)
}

@Composable
internal fun sidePaneExit(): ExitTransition {
    val motion = rememberUiMotion()
    return shrinkHorizontally(motion.spec(UiMotionDefaults.SLOW_MILLIS), shrinkTowards = Alignment.End) +
        fadeOut(motion.itemFadeOut)
}

/**
 * Keeps the content from being laid out again on every frame while side panes move. Text would rewrap, carousels and
 * artwork would resize and everything would shake by rounded pixels. Instead the content takes the width it will end
 * with, [target], at once, and only the edge of the surface around it travels.
 *
 * @param occupied the total width of the side panes once they have finished moving.
 */
@Composable
internal fun steadyContentWidth(
    occupied: Dp,
    target: Dp,
): Modifier {
    val motion = rememberUiMotion()
    // Runs alongside the panes; it differs from its target exactly while they move.
    val animated =
        animateDpAsState(
            targetValue = occupied,
            animationSpec = motion.spec(UiMotionDefaults.SLOW_MILLIS),
            label = "sidePaneWidth",
        )
    return Modifier.layout { measurable, constraints ->
        val width = if (animated.value != occupied) target.roundToPx().coerceAtLeast(0) else constraints.maxWidth
        val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
        layout(constraints.maxWidth, placeable.height) { placeable.placeRelative(0, 0) }
    }
}
