package com.metrolist.shared.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Space between a list row's edges and its content, the same on every platform. */
val ListItemHorizontalPadding = 16.dp
val ListItemVerticalPadding = 8.dp
val ListItemPadding = PaddingValues(horizontal = ListItemHorizontalPadding, vertical = ListItemVerticalPadding)

/**
 * Gap between a screen edge and its content, where headers, card rows and the text of list rows line up. A list row
 * reaches it with 4dp of list padding plus [ListItemHorizontalPadding]; wide windows use [ScreenContentPaddingWide].
 */
val ScreenContentPadding = 20.dp
val ScreenContentPaddingWide = 24.dp

fun screenContentPadding(isWide: Boolean): Dp = if (isWide) ScreenContentPaddingWide else ScreenContentPadding

/**
 * Widens a row past the [sidePadding] of its list, so the row's own padding does not add up with it.
 * The content ends up [sidePadding] from the list edge and the highlight 4dp from it.
 */
fun Modifier.listRowBleed(sidePadding: Dp = 16.dp): Modifier =
    layout { measurable, constraints ->
        if (!constraints.hasBoundedWidth) {
            val placeable = measurable.measure(constraints)
            return@layout layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        }
        val bleed = (sidePadding - 4.dp).roundToPx()
        val width = constraints.maxWidth + bleed * 2
        val placeable = measurable.measure(Constraints(width, width, constraints.minHeight, constraints.maxHeight))
        layout(constraints.maxWidth, placeable.height) { placeable.place(-bleed, 0) }
    }
