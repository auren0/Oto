package com.metrolist.shared.ui.motion

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.metrolist.shared.ui.theme.rememberReducedMotion

/** Durations and curves shared by the screen-level animations, so chips, lists and tiles all move alike. */
object UiMotionDefaults {
    const val QUICK_MILLIS = 200
    const val STANDARD_MILLIS = 250
    const val SLOW_MILLIS = 300

    /** Settles gently, like the Material emphasized-decelerate curve. */
    val Settle: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** Leaves quickly, like the Material emphasized-accelerate curve. */
    val Leave: Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    const val PRESSED_SCALE = 0.97f
    const val POP_SCALE = 0.85f

    /** Low enough to overshoot visibly once, without wobbling. */
    const val BOUNCE_DAMPING = 0.65f
    val ContentShift = 32.dp
}

/**
 * The animation specs of one screen. With [enabled] false (the system turned animations off) every spec jumps to its
 * end value, so callers never need their own check.
 */
@Immutable
class UiMotion internal constructor(
    val enabled: Boolean,
) {
    fun <T> spec(
        durationMillis: Int = UiMotionDefaults.STANDARD_MILLIS,
        easing: Easing = UiMotionDefaults.Settle,
    ): FiniteAnimationSpec<T> = if (enabled) tween(durationMillis, easing = easing) else snap()

    val itemFadeIn: FiniteAnimationSpec<Float> = spec(UiMotionDefaults.STANDARD_MILLIS)
    val itemFadeOut: FiniteAnimationSpec<Float> = spec(UiMotionDefaults.QUICK_MILLIS, UiMotionDefaults.Leave)
    val itemPlacement: FiniteAnimationSpec<IntOffset> = spec(UiMotionDefaults.SLOW_MILLIS)
    val color: FiniteAnimationSpec<Color> = spec(UiMotionDefaults.QUICK_MILLIS)
    val size: FiniteAnimationSpec<IntSize> = spec(UiMotionDefaults.SLOW_MILLIS)

    /** Springs for entries that travel or grow and may overshoot their place a little. */
    val placementBounce: FiniteAnimationSpec<IntOffset> =
        if (enabled) {
            spring(UiMotionDefaults.BOUNCE_DAMPING, Spring.StiffnessMedium, IntOffset.VisibilityThreshold)
        } else {
            snap()
        }
    val popBounce: FiniteAnimationSpec<Float> =
        if (enabled) spring(UiMotionDefaults.BOUNCE_DAMPING, Spring.StiffnessMediumLow) else snap()
}

@Composable
fun rememberUiMotion(): UiMotion {
    // The scale is 0 when the system setting that removes animations is on.
    val scale = rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
    val enabled = scale > 0f && !rememberReducedMotion()
    return remember(enabled) { UiMotion(enabled) }
}

/**
 * Progress of a content swap, for lists whose items are replaced in place when a chip changes. The new content
 * slides in from the side the chip lies on and fades in. [progress] is read from graphicsLayer only, never during
 * composition, so a swap costs no recomposition.
 */
class ContentSwitch internal constructor(
    internal var key: Any?,
    internal var order: Int,
) {
    var progress by mutableFloatStateOf(1f)
        internal set
    var direction = 1
        internal set
}

@Composable
fun rememberContentSwitch(
    key: Any?,
    order: Int,
    motion: UiMotion,
): ContentSwitch {
    val state = remember { ContentSwitch(key, order) }
    if (state.key != key) {
        // Written before the first draw of the new content, so it never shows at full opacity for a frame.
        state.direction = if (order >= state.order) 1 else -1
        state.key = key
        state.order = order
        state.progress = if (motion.enabled) 0f else 1f
    }
    LaunchedEffect(key, motion.enabled) {
        if (state.progress < 1f) {
            animate(state.progress, 1f, animationSpec = motion.spec<Float>(UiMotionDefaults.STANDARD_MILLIS)) { value, _ ->
                state.progress = value
            }
        }
    }
    return state
}

/**
 * Slides and fades a list item with the swap in [switch]. Costs nothing once the swap has finished. The item starts at
 * [minAlpha] of its opacity: content that is already in view and only changes its numbers must not blink out.
 */
fun Modifier.contentSwitch(
    switch: ContentSwitch,
    minAlpha: Float = 0f,
): Modifier =
    graphicsLayer {
        val progress = switch.progress
        if (progress < 1f) {
            alpha = minAlpha + (1f - minAlpha) * progress
            translationX = (1f - progress) * switch.direction * UiMotionDefaults.ContentShift.toPx()
        }
    }

/** Shrinks the element a little while it is pressed. Watches the pointer without consuming it. */
@Composable
fun Modifier.pressScale(motion: UiMotion = rememberUiMotion()): Modifier {
    if (!motion.enabled) return this
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) UiMotionDefaults.PRESSED_SCALE else 1f,
        animationSpec = motion.spec(UiMotionDefaults.QUICK_MILLIS),
        label = "pressScale",
    )
    val slop = LocalViewConfiguration.current.touchSlop
    return this
        .pointerInput(slop) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                pressed = true
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id }
                    val moved = change != null && (change.position - down.position).getDistance() > slop
                } while (change != null && change.pressed && !moved)
                pressed = false
            }
        }.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
}
