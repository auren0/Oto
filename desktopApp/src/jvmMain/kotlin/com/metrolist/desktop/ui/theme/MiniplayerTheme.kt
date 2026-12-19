package com.metrolist.desktop.ui.theme

import androidx.compose.runtime.Composable
import com.metrolist.shared.ui.components.ClearFocusOnOutsidePress

/** The app theme for the miniplayer window, whose buttons also must not stay focused after a click. */
@Composable
fun MiniplayerTheme(content: @Composable () -> Unit) {
    MetrolistTheme {
        ClearFocusOnOutsidePress { content() }
    }
}
