package com.metrolist.shared.ui.screens.library

import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.ui.motion.ContentSwitch
import com.metrolist.shared.ui.motion.UiMotionDefaults

private val ListRowEstimate = 56.dp
private val GridRowEstimate = 96.dp

/**
 * Like contentSwitch, but only for entries of the content that is coming in. Entries of the previous content keep the
 * key they were composed with, so they stay where they are while they fade out.
 */
internal fun Modifier.contentEnter(
    switch: ContentSwitch,
    contentKey: Any?,
): Modifier =
    graphicsLayer {
        val progress = switch.progress
        if (progress < 1f && switch.key == contentKey) {
            alpha = progress
            translationX = (1f - progress) * switch.direction * UiMotionDefaults.ContentShift.toPx()
        }
    }

/** The view mode of the list on screen: a new filter's mode applies only once its list has arrived. */
@Composable
internal fun rememberShownGridView(
    isGridView: Boolean,
    listIsCurrent: Boolean,
): Boolean {
    val holder = remember { BooleanArray(1) { isGridView } }
    if (listIsCurrent) holder[0] = isGridView
    return holder[0]
}

/**
 * Height of a trailing spacer that keeps a partly scrolled header in place when the next list is too short to hold the
 * scroll position. Zero when the list is scrolled to the top or is long enough.
 */
@Composable
internal fun rememberScrollHoldHeight(
    contentKey: Any?,
    state: LazyGridState,
    itemCount: Int,
    isGridView: Boolean,
): Dp {
    val density = LocalDensity.current
    return remember(contentKey) {
        Snapshot.withoutReadObservation {
            val layout = state.layoutInfo
            val offset = if (state.firstVisibleItemIndex == 0) state.firstVisibleItemScrollOffset else 0
            val header = layout.visibleItemsInfo.firstOrNull { it.index == 0 }
            if (offset == 0 || header == null) {
                0.dp
            } else {
                with(density) {
                    val entries =
                        when {
                            itemCount == 0 -> 0.dp
                            isGridView -> GridRowEstimate
                            else -> ListRowEstimate * itemCount
                        }
                    val missing =
                        offset + layout.viewportSize.height - layout.beforeContentPadding -
                            layout.afterContentPadding - header.size.height
                    (missing.toDp() - entries).coerceAtLeast(0.dp)
                }
            }
        }
    }
}

/** Glides back to the top when the content changes while the header is scrolled out of view. */
@Composable
internal fun ScrollToTopOnContentChange(
    contentKey: Any?,
    state: LazyGridState,
) {
    val previous = remember { arrayOf(contentKey) }
    LaunchedEffect(contentKey) {
        if (previous[0] == contentKey) return@LaunchedEffect
        previous[0] = contentKey
        if (state.firstVisibleItemIndex > 0) state.animateScrollToItem(0)
    }
}
