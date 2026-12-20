@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.shared.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.close
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.motion.rememberUiMotion
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

/**
 * The snackbar host every screen uses, so every message can be closed with its close button or by swiping it away.
 * A message with an action stays until it is closed, acted on or its own timeout ends.
 */
@Composable
fun AppSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    snackbar: @Composable (SnackbarData) -> Unit = { data -> AppSnackbar(data) },
) {
    SnackbarHost(hostState, modifier) { data -> DismissibleSnackbar(data, snackbar) }
}

/** Wraps [content] so the message gets a close button and can be swiped away. */
@Composable
fun DismissibleSnackbar(
    data: SnackbarData,
    content: @Composable (SnackbarData) -> Unit,
) {
    val closable = remember(data) { ClosableSnackbarData(data) }
    Box(Modifier.swipeToDismiss(onDismiss = data::dismiss)) { content(closable) }
}

/** A snackbar with the app's own close icon in place of the built-in one. */
@Composable
fun AppSnackbar(
    data: SnackbarData,
    modifier: Modifier = Modifier,
    actionOnNewLine: Boolean = false,
    shape: Shape = SnackbarDefaults.shape,
    containerColor: Color = SnackbarDefaults.color,
    contentColor: Color = SnackbarDefaults.contentColor,
    actionColor: Color = SnackbarDefaults.actionColor,
) {
    val visuals = data.visuals
    val actionLabel = visuals.actionLabel
    Snackbar(
        modifier = modifier,
        action =
            actionLabel?.let {
                {
                    TextButton(
                        onClick = data::performAction,
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.textButtonColors(contentColor = actionColor),
                    ) { Text(it) }
                }
            },
        dismissAction =
            if (visuals.withDismissAction) {
                {
                    IconButton(onClick = data::dismiss) {
                        Icon(MetrolistIcons.Default.Close, contentDescription = stringResource(Res.string.close))
                    }
                }
            } else {
                null
            },
        actionOnNewLine = actionOnNewLine,
        shape = shape,
        containerColor = containerColor,
        contentColor = contentColor,
        dismissActionContentColor = contentColor,
    ) { Text(visuals.message) }
}

private class ClosableSnackbarData(
    private val source: SnackbarData,
) : SnackbarData by source {
    override val visuals: SnackbarVisuals =
        object : SnackbarVisuals by source.visuals {
            override val withDismissAction: Boolean = true
        }
}

@Composable
private fun Modifier.swipeToDismiss(onDismiss: () -> Unit): Modifier {
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val motion = rememberUiMotion()
    val currentDismiss by rememberUpdatedState(onDismiss)
    var width by remember { mutableIntStateOf(1) }
    return this
        .onSizeChanged { width = it.width.coerceAtLeast(1) }
        .pointerInput(Unit) {
            detectHorizontalDragGestures(
                onDragEnd = {
                    scope.launch {
                        if (abs(offset.value) > width * DISMISS_FRACTION) {
                            offset.animateTo(if (offset.value > 0) width * 1.2f else -width * 1.2f, motion.spec())
                            currentDismiss()
                        } else {
                            offset.animateTo(0f, motion.spec())
                        }
                    }
                },
                onDragCancel = { scope.launch { offset.animateTo(0f, motion.spec()) } },
            ) { change, dragAmount ->
                change.consume()
                scope.launch { offset.snapTo(offset.value + dragAmount) }
            }
        }.graphicsLayer {
            translationX = offset.value
            alpha = 1f - (abs(offset.value) / width).coerceIn(0f, 1f) * 0.8f
        }
}

private const val DISMISS_FRACTION = 0.35f
