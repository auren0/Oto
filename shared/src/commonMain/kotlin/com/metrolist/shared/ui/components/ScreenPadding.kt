package com.metrolist.shared.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Window width from which screens use [ScreenContentPaddingWide] instead of [ScreenContentPadding]. */
private val WideScreenWidth = 840.dp

/** The side margin for the current window: [ScreenContentPadding], or [ScreenContentPaddingWide] on wide windows. */
@Composable
fun rememberScreenContentPadding(): Dp {
    val widthPx = LocalWindowInfo.current.containerSize.width
    val density = LocalDensity.current
    return screenContentPadding(with(density) { widthPx.toDp() } >= WideScreenWidth)
}

/** Keeps the content one screen margin away from the left and right edge. */
@Composable
fun Modifier.screenMargin(): Modifier = padding(horizontal = rememberScreenContentPadding())

/** Side margins for a lazy list or grid; [bottom] and [top] stay as given. */
@Composable
fun screenContentPaddingValues(
    top: Dp = 0.dp,
    bottom: Dp = 0.dp,
): PaddingValues {
    val side = rememberScreenContentPadding()
    return PaddingValues(start = side, top = top, end = side, bottom = bottom)
}
