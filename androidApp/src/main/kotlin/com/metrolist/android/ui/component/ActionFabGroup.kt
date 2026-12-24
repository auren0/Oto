package com.metrolist.android.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.metrolist.android.recognition.MusicRecognitionService
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.fab_label_identify_song
import com.metrolist.shared.generated.resources.fab_label_shuffle
import com.metrolist.shared.generated.resources.listening
import com.metrolist.shared.generated.resources.processing
import com.metrolist.shared.generated.resources.recognize_music
import com.metrolist.shared.generated.resources.shuffle
import com.metrolist.shared.recognition.RecognitionStatus
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.motion.UiMotion
import com.metrolist.shared.ui.motion.UiMotionDefaults
import com.metrolist.shared.ui.motion.rememberUiMotion
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** Space lists keep below their last row so it can scroll clear of the buttons. */
val ActionFabGroupClearance = 144.dp
val RecognitionFabClearance = 80.dp

private val FabShape = RoundedCornerShape(18.dp)
private val PrimaryFabSize = 60.dp
private val RecognitionFabSize = 44.dp
private val PrimaryIconSize = 26.dp
private val RecognitionIconSize = 22.dp
private const val PRESSED_FAB_SCALE = 0.9f

/** How long the list has to rest after scrolling down before the labels come back. */
private const val EXPAND_AFTER_REST_MILLIS = 700L

/** Whether the buttons show their labels, driven by the scrolling of the content given [connection]. */
class ActionFabExpansion internal constructor(
    private val onRest: (expand: () -> Unit) -> Job,
) {
    var expanded by mutableStateOf(true)
        private set
    private var pendingExpand: Job? = null

    val connection =
        object : NestedScrollConnection {
            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source == NestedScrollSource.UserInput) {
                    when {
                        available.y < -1f -> {
                            pendingExpand?.cancel()
                            expanded = false
                        }
                        available.y > 1f -> expanded = true
                    }
                }
                return Offset.Zero
            }

            // Called once a drag and its fling are over.
            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity,
            ): Velocity {
                pendingExpand?.cancel()
                if (!expanded) pendingExpand = onRest { expanded = true }
                return Velocity.Zero
            }
        }
}

@Composable
fun rememberActionFabExpansion(): ActionFabExpansion {
    val scope = rememberCoroutineScope()
    return remember(scope) {
        ActionFabExpansion { expand ->
            scope.launch {
                delay(EXPAND_AFTER_REST_MILLIS)
                expand()
            }
        }
    }
}

/**
 * The bottom-end action buttons of Home and Search: recognition, and below it shuffle where [onShuffle] is given.
 * The buttons are aligned to the end and show their labels while [expanded], otherwise only their icons.
 */
@Composable
fun ActionFabGroup(
    visible: Boolean,
    onRecognizeMusic: () -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = true,
    onShuffle: (() -> Unit)? = null,
) {
    val motion = rememberUiMotion()
    // Starts hidden so that the group also animates in when the screen is entered.
    val visibility = remember { MutableTransitionState(false) }
    visibility.targetState = visible
    val origin = TransformOrigin(1f, 1f)
    AnimatedVisibility(
        visibleState = visibility,
        enter =
            fadeIn(motion.spec()) +
                scaleIn(motion.spec(), initialScale = UiMotionDefaults.POP_SCALE, transformOrigin = origin) +
                slideInVertically(motion.spec()) { it / 3 },
        exit =
            fadeOut(motion.spec(UiMotionDefaults.QUICK_MILLIS, UiMotionDefaults.Leave)) +
                scaleOut(motion.spec(), targetScale = UiMotionDefaults.POP_SCALE, transformOrigin = origin) +
                slideOutVertically(motion.spec()) { it / 3 },
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            // The recognition button is 44 dp in a 48 dp slot, so this leaves 12 dp between the two shapes.
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.End,
        ) {
            RecognitionFab(onClick = onRecognizeMusic, expanded = expanded, motion = motion)
            if (onShuffle != null) {
                val interactionSource = remember { MutableInteractionSource() }
                FloatingActionButton(
                    onClick = onShuffle,
                    modifier =
                        Modifier
                            .pressSpring(interactionSource, motion)
                            .height(PrimaryFabSize)
                            .widthIn(min = PrimaryFabSize),
                    shape = FabShape,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    interactionSource = interactionSource,
                ) {
                    FabContent(
                        label = stringResource(Res.string.fab_label_shuffle),
                        expanded = expanded,
                        height = PrimaryFabSize,
                        iconSize = PrimaryIconSize,
                        motion = motion,
                    ) {
                        Icon(
                            imageVector = MetrolistIcons.Rounded.Shuffle,
                            contentDescription = stringResource(Res.string.shuffle),
                            modifier = Modifier.size(PrimaryIconSize),
                        )
                    }
                }
            }
        }
    }
}

/**
 * The icon of a button and, while [expanded], its label. Collapsed it is as wide as [height]; the label's width is
 * animated, and the buttons overlay the screen, so nothing around them is laid out again.
 */
@Composable
private fun FabContent(
    label: String,
    expanded: Boolean,
    height: Dp,
    iconSize: Dp,
    motion: UiMotion,
    icon: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.padding(horizontal = (height - iconSize) / 2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        AnimatedVisibility(
            visible = expanded,
            enter =
                expandHorizontally(motion.spec<IntSize>(), expandFrom = Alignment.Start) +
                    slideInHorizontally(motion.spec<IntOffset>()) { it / 4 } +
                    fadeIn(motion.spec()),
            exit =
                shrinkHorizontally(motion.spec<IntSize>(), shrinkTowards = Alignment.Start) +
                    slideOutHorizontally(motion.spec<IntOffset>()) { it / 4 } +
                    fadeOut(motion.spec(UiMotionDefaults.QUICK_MILLIS)),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                // The icon already describes the button.
                modifier = Modifier.padding(start = 8.dp).clearAndSetSemantics {},
            )
        }
    }
}

/** Shows that recognition is running, wherever it was started from. Tapping does the same as when idle. */
@Composable
private fun RecognitionFab(
    onClick: () -> Unit,
    expanded: Boolean,
    motion: UiMotion,
) {
    val status by MusicRecognitionService.status.collectAsStateWithLifecycle()
    val listening = status is RecognitionStatus.Listening
    val processing = status is RecognitionStatus.Processing
    val state =
        when {
            listening -> stringResource(Res.string.listening)
            processing -> stringResource(Res.string.processing)
            else -> null
        }
    val accent = MaterialTheme.colorScheme.primary
    val interactionSource = remember { MutableInteractionSource() }
    FloatingActionButton(
        onClick = onClick,
        modifier =
            Modifier
                .pressSpring(interactionSource, motion)
                // The touch target reaches 48 dp by itself; this keeps the layout slot that size too.
                .padding(vertical = 2.dp)
                .then(if (listening) Modifier.listeningRing(accent, motion) else Modifier)
                .height(RecognitionFabSize)
                .widthIn(min = RecognitionFabSize)
                .semantics { if (state != null) stateDescription = state },
        shape = FabShape,
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        interactionSource = interactionSource,
    ) {
        FabContent(
            label = stringResource(Res.string.fab_label_identify_song),
            expanded = expanded,
            height = RecognitionFabSize,
            iconSize = RecognitionIconSize,
            motion = motion,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Crossfade(
                    targetState = listening || processing,
                    animationSpec = motion.spec(UiMotionDefaults.QUICK_MILLIS),
                    label = "recognitionIcon",
                ) { busy ->
                    Icon(
                        imageVector = if (busy) MetrolistIcons.Rounded.Mic else MetrolistIcons.Outlined.AudioCapture,
                        contentDescription = stringResource(Res.string.recognize_music),
                        modifier = Modifier.size(RecognitionIconSize),
                    )
                }
                if (processing) {
                    val ring = Modifier.requiredSize(34.dp)
                    if (motion.enabled) {
                        CircularProgressIndicator(modifier = ring, color = accent, strokeWidth = 2.dp)
                    } else {
                        CircularProgressIndicator(progress = { 1f }, modifier = ring, color = accent, strokeWidth = 2.dp)
                    }
                }
            }
        }
    }
}

/** A ring that leaves the button and fades, repeating. Without animations it stays still around the button. */
@Composable
private fun Modifier.listeningRing(
    color: Color,
    motion: UiMotion,
): Modifier {
    val progress =
        if (motion.enabled) {
            rememberInfiniteTransition(label = "listening").animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
                label = "listeningRing",
            )
        } else {
            null
        }
    return drawBehind {
        val fraction = progress?.value ?: 0.3f
        val spread = 10.dp.toPx() * fraction
        drawRoundRect(
            color = color.copy(alpha = 1f - fraction),
            topLeft = Offset(-spread, -spread),
            size = Size(size.width + spread * 2, size.height + spread * 2),
            cornerRadius = CornerRadius(18.dp.toPx() + spread),
            style = Stroke(width = 2.5.dp.toPx()),
        )
    }
}

/** Squeezes the button while pressed and springs it back. */
@Composable
private fun Modifier.pressSpring(
    interactionSource: MutableInteractionSource,
    motion: UiMotion,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale =
        animateFloatAsState(
            targetValue = if (pressed && motion.enabled) PRESSED_FAB_SCALE else 1f,
            animationSpec = motion.popBounce,
            label = "fabPress",
        )
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}
