package com.metrolist.shared.ui.motion

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

/**
 * Enter and exit transitions of the elements that appear and disappear inside a screen: messages, banners, hints,
 * bars. They follow the specs of [UiMotion], so they jump when the system turned animations off.
 */
val UiMotion.expandIn: EnterTransition
    get() =
        if (enabled) {
            fadeIn(spec(UiMotionDefaults.STANDARD_MILLIS)) +
                expandVertically(spec(UiMotionDefaults.SLOW_MILLIS))
        } else {
            EnterTransition.None
        }

val UiMotion.shrinkOut: ExitTransition
    get() =
        if (enabled) {
            fadeOut(spec(UiMotionDefaults.QUICK_MILLIS, UiMotionDefaults.Leave)) +
                shrinkVertically(spec(UiMotionDefaults.STANDARD_MILLIS))
        } else {
            ExitTransition.None
        }

/** A small element that grows from slightly smaller while it fades in, like a badge or a floating button. */
val UiMotion.popIn: EnterTransition
    get() =
        if (enabled) {
            fadeIn(spec(UiMotionDefaults.STANDARD_MILLIS)) +
                scaleIn(spec(UiMotionDefaults.STANDARD_MILLIS), initialScale = UiMotionDefaults.POP_SCALE)
        } else {
            EnterTransition.None
        }

val UiMotion.popOut: ExitTransition
    get() =
        if (enabled) {
            fadeOut(spec(UiMotionDefaults.QUICK_MILLIS, UiMotionDefaults.Leave)) +
                scaleOut(
                    spec(UiMotionDefaults.QUICK_MILLIS, UiMotionDefaults.Leave),
                    targetScale = UiMotionDefaults.POP_SCALE,
                )
        } else {
            ExitTransition.None
        }

/** Two states of one element that replace each other: the old one fades out, then the new one fades in. */
fun fadeThroughTransition(motion: UiMotion): ContentTransform =
    if (motion.enabled) {
        fadeIn(
            tween(UiMotionDefaults.STANDARD_MILLIS, delayMillis = UiMotionDefaults.QUICK_MILLIS / 2, easing = UiMotionDefaults.Settle),
        ) togetherWith
            fadeOut(motion.spec(UiMotionDefaults.QUICK_MILLIS, UiMotionDefaults.Leave))
    } else {
        EnterTransition.None togetherWith ExitTransition.None
    }

/** Animates a change of the element's own size, for example when a hint above it appears. */
@Composable
fun Modifier.animatedSize(motion: UiMotion = rememberUiMotion()): Modifier = if (motion.enabled) animateContentSize(motion.size) else this

/**
 * Shows [content] while [visible] is true and expands it in and out. Use it instead of an `if` around a message, banner
 * or hint, so the rest of the screen moves smoothly instead of jumping.
 */
@Composable
fun ExpandingVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable AnimatedVisibilityScope.() -> Unit,
) {
    val motion = rememberUiMotion()
    AnimatedVisibility(visible, modifier, enter = motion.expandIn, exit = motion.shrinkOut, content = content)
}

/**
 * Like [ExpandingVisibility] for a value that may be missing, such as an error message. The last value stays in
 * [content] while it leaves, so the text does not vanish before the box has closed.
 */
@Composable
fun <T : Any> ExpandingValueVisibility(
    value: T?,
    modifier: Modifier = Modifier,
    content: @Composable AnimatedVisibilityScope.(T) -> Unit,
) {
    var lastValue by remember { mutableStateOf(value) }
    if (value != null) lastValue = value
    ExpandingVisibility(visible = value != null, modifier = modifier) {
        lastValue?.let { content(it) }
    }
}
