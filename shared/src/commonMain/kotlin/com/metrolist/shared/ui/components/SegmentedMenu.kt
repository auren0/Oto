package com.metrolist.shared.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val OuterCorner = 20.dp
private val InnerCorner = 4.dp
private val SegmentGap = 2.dp

// The menu keeps this much around its entries, so its own corners run parallel to the outer ones.
private val MenuInset = 8.dp

/**
 * The corners of entry [index] of [count] in a segmented list: large at the two ends of the list, small where entries
 * meet.
 */
fun segmentedShape(
    index: Int,
    count: Int,
): RoundedCornerShape {
    val top = if (index <= 0) OuterCorner else InnerCorner
    val bottom = if (index >= count - 1) OuterCorner else InnerCorner
    return RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
}

/** The tonal background of a segmented entry, one step above the menu it sits in. */
val segmentedMenuItemColor: Color
    @Composable get() = MaterialTheme.colorScheme.surfaceContainerHighest

/** Keeps a segmented entry inside the menu and leaves the gap to its neighbours. */
fun Modifier.segmentedMenuItemPadding(): Modifier = padding(horizontal = MenuInset, vertical = SegmentGap / 2)

/**
 * Finds the first and last entry of a menu whose entries do not know which of them ended up in it, such as the overflow
 * menu of a button group.
 */
@Stable
class SegmentedMenuState {
    private val entries = mutableStateListOf<Int>()

    @Composable
    fun shape(index: Int): RoundedCornerShape {
        DisposableEffect(index) {
            entries.add(index)
            onDispose { entries.remove(index) }
        }
        val first = entries.minOrNull() ?: index
        val last = entries.maxOrNull() ?: index
        return segmentedShape(index - first, last - first + 1)
    }
}

@Composable
fun rememberSegmentedMenuState(): SegmentedMenuState = remember { SegmentedMenuState() }

/** Rounds the dropdown menus opened inside [content] to fit segmented entries. */
@Composable
fun SegmentedMenuTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        shapes = MaterialTheme.shapes.copy(extraSmall = RoundedCornerShape(OuterCorner + MenuInset)),
        content = content,
    )
}
