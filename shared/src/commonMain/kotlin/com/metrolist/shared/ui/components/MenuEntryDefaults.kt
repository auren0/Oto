package com.metrolist.shared.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp

/** The one look of a menu entry's label and icon, matching Material's own dropdown menu items. */
object MenuEntryDefaults {
    val textStyle: TextStyle
        @Composable get() = MaterialTheme.typography.labelLarge

    val descriptionStyle: TextStyle
        @Composable get() = MaterialTheme.typography.bodySmall

    val iconSize = 20.dp
    val minHeight = 48.dp
}
