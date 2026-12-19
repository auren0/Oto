@file:Suppress("ktlint:standard:max-line-length")

package com.metrolist.shared.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

// Generated from Material Symbols and rendered with fixed status colors.
object SongStatusIcons {
    val Explicit: ImageVector by lazy {
        materialSymbol(
            name = "SongStatus.Explicit",
            pathData = "M360-280h240v-80H440v-80h160v-80H440v-80h160v-80H360v400ZM200-120q-33 0-56.5-23.5T120-200v-560q0-33 23.5-56.5T200-840h560q33 0 56.5 23.5T840-760v560q0 33-23.5 56.5T760-120H200Zm0-80h560v-560H200v560Zm0-560v560-560Z",
            fill = Color(0xFFBFC8CC),
            defaultSize = 10.dp,
        )
    }

    val Saved: ImageVector get() = FluentIcons.LibraryFilledStatus

    val Liked: ImageVector get() = FluentIcons.HeartFilledStatus

    val Downloaded: ImageVector get() = FluentIcons.ArrowCircleDownFilledStatus
}
