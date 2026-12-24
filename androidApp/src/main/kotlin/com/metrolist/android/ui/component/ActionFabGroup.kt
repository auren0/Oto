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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.metrolist.android.recognition.MusicRecognitionService
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.listening
import com.metrolist.shared.generated.resources.processing
import com.metrolist.shared.generated.resources.recognize_music
import com.metrolist.shared.generated.resources.shuffle
import com.metrolist.shared.recognition.RecognitionStatus
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.motion.UiMotion
import com.metrolist.shared.ui.motion.UiMotionDefaults
import com.metrolist.shared.ui.motion.rememberUiMotion
import org.jetbrains.compose.resources.stringResource

/** Space lists keep below their last row so it can scroll clear of the buttons. */
val ActionFabGroupClearance = 144.dp
val RecognitionFabClearance = 80.dp

private val FabShape = RoundedCornerShape(18.dp)
private val PrimaryFabSize = 60.dp
private val RecognitionFabSize = 44.dp
private const val PRESSED_FAB_SCALE = 0.9f

/**
 * The bottom-end action buttons of Home and Search: recognition, and below it shuffle where [onShuffle] is given.
 * Both screens share the column width, so the recognition button sits on the same axis.
 */
@Composable
fun ActionFabGroup(
    visible: Boolean,
    onRecognizeMusic: () -> Unit,
    modifier: Modifier = Modifier,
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
            modifier = Modifier.padding(16.dp).width(PrimaryFabSize),
            // The recognition button has a 48 dp touch box around 44 dp, so this leaves 12 dp between the two shapes.
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            RecognitionFab(onClick = onRecognizeMusic, motion = motion)
            if (onShuffle != null) {
                val interactionSource = remember { MutableInteractionSource() }
                FloatingActionButton(
                    onClick = onShuffle,
                    modifier = Modifier.pressSpring(interactionSource, motion).size(PrimaryFabSize),
                    shape = FabShape,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    interactionSource = interactionSource,
                ) {
                    Icon(
                        imageVector = MetrolistIcons.Rounded.Shuffle,
                        contentDescription = stringResource(Res.string.shuffle),
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }
    }
}

/** Shows that recognition is running, wherever it was started from. Tapping does the same as when idle. */
@Composable
private fun RecognitionFab(
    onClick: () -> Unit,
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
    Box(contentAlignment = Alignment.Center) {
        if (processing) {
            val ring = Modifier.requiredSize(58.dp)
            if (motion.enabled) {
                CircularProgressIndicator(modifier = ring, color = accent, strokeWidth = 2.dp)
            } else {
                CircularProgressIndicator(progress = { 1f }, modifier = ring, color = accent, strokeWidth = 2.dp)
            }
        }
        FloatingActionButton(
            onClick = onClick,
            modifier =
                Modifier
                    .then(if (listening) Modifier.listeningRing(accent, motion) else Modifier)
                    .pressSpring(interactionSource, motion)
                    .minimumInteractiveComponentSize()
                    .size(RecognitionFabSize)
                    .semantics { if (state != null) stateDescription = state },
            shape = FabShape,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            interactionSource = interactionSource,
        ) {
            Crossfade(
                targetState = listening || processing,
                animationSpec = motion.spec(UiMotionDefaults.QUICK_MILLIS),
                label = "recognitionIcon",
            ) { busy ->
                Icon(
                    imageVector = if (busy) MetrolistIcons.Rounded.Mic else MetrolistIcons.Outlined.AudioCapture,
                    contentDescription = stringResource(Res.string.recognize_music),
                    modifier = Modifier.size(22.dp),
                )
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
        val side = RecognitionFabSize.toPx() + spread * 2
        drawRoundRect(
            color = color.copy(alpha = 1f - fraction),
            topLeft = Offset((size.width - side) / 2, (size.height - side) / 2),
            size = Size(side, side),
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
