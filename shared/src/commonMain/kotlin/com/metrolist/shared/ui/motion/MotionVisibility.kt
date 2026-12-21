package com.metrolist.shared.ui.motion

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/**
 * Shows a row, panel or banner that comes and goes with a condition. It grows and fades in, and shrinks and fades out,
 * so the content below it slides instead of jumping. With animations turned off it appears and disappears at once.
 */
@Composable
fun MotionVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    motion: UiMotion = rememberUiMotion(),
    content: @Composable ColumnScope.() -> Unit,
) {
    val sizeIn: FiniteAnimationSpec<IntSize> = motion.spec(UiMotionDefaults.SLOW_MILLIS)
    val sizeOut: FiniteAnimationSpec<IntSize> = motion.spec(UiMotionDefaults.STANDARD_MILLIS, UiMotionDefaults.Leave)
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = expandVertically(sizeIn) + fadeIn(motion.itemFadeIn),
        exit = shrinkVertically(sizeOut) + fadeOut(motion.itemFadeOut),
    ) {
        Column(content = content)
    }
}

/** The same for items that come and go inside a [Row]: they grow sideways and the neighbours slide. */
@Composable
fun RowScope.MotionVisibilityInRow(
    visible: Boolean,
    modifier: Modifier = Modifier,
    motion: UiMotion = rememberUiMotion(),
    content: @Composable RowScope.() -> Unit,
) {
    val sizeIn: FiniteAnimationSpec<IntSize> = motion.spec(UiMotionDefaults.SLOW_MILLIS)
    val sizeOut: FiniteAnimationSpec<IntSize> = motion.spec(UiMotionDefaults.STANDARD_MILLIS, UiMotionDefaults.Leave)
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = expandHorizontally(sizeIn) + fadeIn(motion.itemFadeIn),
        exit = shrinkHorizontally(sizeOut) + fadeOut(motion.itemFadeOut),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, content = content)
    }
}

/** Smooths a height change of the content, for panels whose rows come and go inside one parent. */
fun Modifier.smoothHeight(motion: UiMotion): Modifier = if (motion.enabled) animateContentSize(motion.size) else this
