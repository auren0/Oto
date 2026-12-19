package com.metrolist.desktop.window

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.metrolist.desktop.state.app.UiState
import com.metrolist.desktop.ui.components.DesktopTitleBarHeight
import com.metrolist.desktop.utils.WindowDragHandle

/**
 * Onboarding has no title bar, so this lays a drag strip over its top edge. The strip also covers the card header,
 * which has no controls; the window buttons are drawn above it.
 */
@Composable
internal fun DesktopWindowScope.OnboardingWindowDrag(
    onMaximized: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box {
        content()
        WindowDragHandle(isMaximized = UiState.isMaximized, onRestoreFromMaximized = onMaximized) {
            Box(Modifier.fillMaxWidth().height(DesktopTitleBarHeight * 2))
        }
    }
}
