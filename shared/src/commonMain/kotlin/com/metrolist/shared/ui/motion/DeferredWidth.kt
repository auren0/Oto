package com.metrolist.shared.ui.motion

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp

/**
 * Like `Modifier.width`, but reads [width] while measuring. An animating panel then only lays out again each frame
 * instead of recomposing everything that would otherwise have to pass the new width down.
 */
fun Modifier.deferredWidth(width: () -> Dp): Modifier =
    layout { measurable, constraints ->
        val pixels = width().roundToPx().coerceIn(constraints.minWidth, constraints.maxWidth)
        val placeable = measurable.measure(constraints.copy(minWidth = pixels, maxWidth = pixels))
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
