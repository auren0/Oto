@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.shared.ui.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.constants.WideNavigationRailExpandedWidth
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.drag_to_reorder_x
import com.metrolist.shared.ui.haptics.HapticEvent
import com.metrolist.shared.ui.haptics.rememberMetrolistHaptics
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.motion.UiMotion
import com.metrolist.shared.ui.motion.UiMotionDefaults
import com.metrolist.shared.ui.motion.rememberUiMotion
import com.metrolist.shared.ui.utils.DragScrollableColumn
import org.jetbrains.compose.resources.stringResource
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/** The rail grows a little while editing, so the labels keep their line beside the checkbox and the handle. */
internal val SidebarEditingWidth = WideNavigationRailExpandedWidth + 20.dp

// The expanded rail keeps this much of its width away from its content.
private val RailContentInset = 28.dp

private const val HIDDEN_SCALE = 0.96f
private const val HIDDEN_ALPHA = 0.3f

/**
 * Cross-fades the rail between its normal and editing lists. Both put icons and labels in the same places, so only the
 * editing controls seem to move.
 */
@Composable
internal fun SidebarEditSwitch(
    isEditing: Boolean,
    content: @Composable AnimatedVisibilityScope.(isEditing: Boolean) -> Unit,
) {
    val motion = rememberUiMotion()
    AnimatedContent(
        targetState = isEditing,
        modifier = Modifier.fillMaxWidth(),
        transitionSpec = {
            fadeIn(motion.spec(UiMotionDefaults.STANDARD_MILLIS)) togetherWith
                fadeOut(motion.spec(UiMotionDefaults.QUICK_MILLIS)) using SizeTransform(clip = false) { _, _ -> motion.size }
        },
        contentAlignment = Alignment.TopStart,
        label = "sidebarEdit",
        content = { editing -> content(editing) },
    )
}

/** The pencil of the sidebar turning into the check mark and back. [progress] is 1 while editing. */
@Composable
fun SidebarEditIcon(
    progress: () -> Float,
    contentDescription: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Box(modifier) {
        Icon(
            MetrolistIcons.Default.Edit,
            contentDescription = null,
            tint = tint,
            modifier =
                Modifier.size(18.dp).graphicsLayer {
                    alpha = 1f - progress().coerceIn(0f, 1f)
                    rotationZ = 90f * progress()
                },
        )
        Icon(
            MetrolistIcons.Default.Check,
            contentDescription = contentDescription,
            tint = tint,
            modifier =
                Modifier.size(18.dp).graphicsLayer {
                    alpha = progress().coerceIn(0f, 1f)
                    rotationZ = -90f * (1f - progress())
                },
        )
    }
}

@Composable
internal fun <T> AnimatedVisibilityScope.EditingSidebarList(
    items: List<AdaptiveNavigationItem<T>>,
    expanded: Boolean,
    onReorderFinished: (List<T>) -> Unit,
    onToggleVisibility: (T) -> Unit,
) {
    val motion = rememberUiMotion()
    val haptics = rememberMetrolistHaptics()
    val itemKeys = items.map { it.key }
    var itemOrder by remember(itemKeys) { mutableStateOf(itemKeys) }
    var pendingReorder by remember { mutableStateOf(false) }
    val editingItems = itemOrder.mapNotNull { key -> items.firstOrNull { it.key == key } }
    val lazyListState = rememberLazyListState()
    val reorderableState =
        rememberReorderableLazyListState(lazyListState) { from, to ->
            itemOrder = itemOrder.toMutableList().apply { add(to.index, removeAt(from.index)) }
            pendingReorder = true
            haptics.perform(HapticEvent.DRAG_SNAP)
        }
    LaunchedEffect(reorderableState.isAnyItemDragging) {
        if (!reorderableState.isAnyItemDragging && pendingReorder) {
            pendingReorder = false
            if (itemOrder != itemKeys) onReorderFinished(itemOrder)
        }
    }
    DragScrollableColumn(
        state = lazyListState,
        modifier =
            Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .clipToBounds()
                // Laid out at the final width from the start, so labels do not reflow while the rail is still widening.
                .then(
                    if (expanded) {
                        Modifier
                            .wrapContentWidth(Alignment.Start, unbounded = true)
                            .width(SidebarEditingWidth - RailContentInset)
                    } else {
                        Modifier
                    },
                ),
    ) {
        itemsIndexed(editingItems, key = { _, item -> item.key.toString() }) { _, item ->
            ReorderableItem(
                reorderableState,
                key = item.key.toString(),
                animateItemModifier = Modifier.animateItem(motion.itemFadeIn, motion.placementBounce, motion.itemFadeOut),
            ) { isDragging ->
                EditingSidebarNavItem(
                    item = item,
                    motion = motion,
                    onToggleVisibility = { onToggleVisibility(item.key) },
                    expanded = expanded,
                    isDragging = isDragging,
                    handleModifier =
                        Modifier.draggableHandle(
                            onDragStarted = { haptics.perform(HapticEvent.DRAG_START) },
                        ),
                )
            }
        }
    }
}

@Composable
private fun <T> AnimatedVisibilityScope.EditingSidebarNavItem(
    item: AdaptiveNavigationItem<T>,
    motion: UiMotion,
    onToggleVisibility: () -> Unit,
    expanded: Boolean,
    isDragging: Boolean,
    handleModifier: Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val contentColor by animateColorAsState(
        if (item.visible) colorScheme.onSurface else colorScheme.onSurface.copy(alpha = HIDDEN_ALPHA),
        motion.color,
    )
    val background by animateColorAsState(
        if (isDragging) colorScheme.secondaryContainer else colorScheme.secondaryContainer.copy(alpha = 0f),
        motion.color,
    )
    val scale by animateFloatAsState(if (item.visible) 1f else HIDDEN_SCALE, motion.popBounce)
    val handleInteractionSource = remember { MutableInteractionSource() }
    val isHandleHovered by handleInteractionSource.collectIsHoveredAsState()
    val controlEnter =
        if (motion.enabled) {
            fadeIn(motion.spec(UiMotionDefaults.STANDARD_MILLIS)) +
                expandHorizontally(motion.spec(UiMotionDefaults.SLOW_MILLIS))
        } else {
            EnterTransition.None
        }
    val controlExit =
        if (motion.enabled) {
            fadeOut(motion.spec(UiMotionDefaults.QUICK_MILLIS)) +
                shrinkHorizontally(motion.spec(UiMotionDefaults.STANDARD_MILLIS))
        } else {
            ExitTransition.None
        }
    val contentModifier =
        Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            // Keeps the left edges of the icon and the label in line with the other rows.
            transformOrigin = TransformOrigin(0f, 0.5f)
        }
    Row(
        // Same height, inset and icon gap as the drawer item outside editing.
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp)
                .height(56.dp)
                .background(color = background, shape = MaterialTheme.shapes.small)
                .padding(start = if (expanded) 24.dp else 8.dp, end = if (expanded) 4.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (expanded) {
            Icon(
                item.icon,
                contentDescription = null,
                tint = contentColor,
                modifier = contentModifier.size(24.dp),
            )
            Spacer(Modifier.width(12.dp))
            Text(
                item.label,
                style = MaterialTheme.typography.bodyMedium,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).then(contentModifier),
            )
            Box(Modifier.animateEnterExit(controlEnter, controlExit)) {
                Checkbox(
                    checked = item.visible,
                    onCheckedChange = { onToggleVisibility() },
                    colors = CheckboxDefaults.colors(checkedColor = colorScheme.primary),
                    modifier = Modifier.size(40.dp),
                )
            }
        } else {
            IconButton(
                onClick = onToggleVisibility,
                modifier = Modifier.size(40.dp),
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(
                    item.icon,
                    contentDescription = item.label,
                    tint = contentColor,
                    modifier = contentModifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
        }
        Box(Modifier.animateEnterExit(controlEnter, controlExit)) {
            Icon(
                MetrolistIcons.Default.DragIndicator,
                contentDescription = stringResource(Res.string.drag_to_reorder_x, item.label),
                tint = if (isDragging || isHandleHovered) colorScheme.primary else colorScheme.onSurfaceVariant,
                modifier =
                    handleModifier
                        .hoverable(handleInteractionSource)
                        .size(24.dp),
            )
        }
    }
}
