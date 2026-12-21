package com.metrolist.shared.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Outline (regular) Fluent glyphs that the generated icon set only has as filled ones, for menus where every entry
 * must use the same style. Path data comes from the same `@fluentui/svg-icons` package as [FluentIcons].
 */
object MenuOutlineIcons {
    val VideoClip: ImageVector by lazy {
        outline(
            "Fluent.VideoClipRegular",
            "M2 6.25C2 4.45 3.46 3 5.25 3h13.5C20.55 3 22 4.46 22 6.25v11.5c0 1.8-1.46 3.25-3.25 3.25H5.25A3.25 3.25 0 0 1 2 17.75zM5.25 4.5c-.97 0-1.75.78-1.75 1.75v11.5c0 .97.78 1.75 1.75 1.75h13.5c.97 0 1.75-.78 1.75-1.75V6.25c0-.97-.78-1.75-1.75-1.75zM9 9.25v5.5a1 1 0 0 0 1.48.88l5-2.75a1 1 0 0 0 0-1.76l-5-2.75A1 1 0 0 0 9 9.25",
        )
    }

    val PictureInPicture: ImageVector by lazy {
        outline(
            "Fluent.PictureInPictureRegular",
            "M2 6.25C2 4.45 3.46 3 5.25 3h13.5C20.55 3 22 4.46 22 6.25V12h-1.5V6.25c0-.97-.78-1.75-1.75-1.75H5.25c-.97 0-1.75.78-1.75 1.75v9.5c0 .97.78 1.75 1.75 1.75H11V19H5.25A3.25 3.25 0 0 1 2 15.75zM14 13a2 2 0 0 0-2 2v5c0 1.1.9 2 2 2h7a2 2 0 0 0 2-2v-5a2 2 0 0 0-2-2z",
        )
    }

    val ClosedCaption: ImageVector by lazy {
        outline(
            "Fluent.ClosedCaptionRegular",
            "M18.75 4C20.55 4 22 5.46 22 7.25v9.5c0 1.8-1.46 3.25-3.25 3.25H5.25A3.25 3.25 0 0 1 2 16.75v-9.5a3.25 3.25 0 0 1 3.07-3.24L5.25 4zm0 1.5H5.11c-.9.08-1.61.83-1.61 1.75v9.5c0 .97.78 1.75 1.75 1.75h13.5c.97 0 1.75-.78 1.75-1.75v-9.5c0-.97-.78-1.75-1.75-1.75M5.5 12c0-3.15 2.71-4.78 5.12-3.4a.75.75 0 0 1-.74 1.3C8.48 9.1 7 10 7 12s1.48 2.9 2.88 2.1a.75.75 0 0 1 .74 1.3c-2.4 1.37-5.12-.26-5.12-3.4m7.5 0c0-3.15 2.71-4.78 5.12-3.4a.75.75 0 0 1-.74 1.3c-1.4-.8-2.88.1-2.88 2.1s1.48 2.9 2.88 2.1a.75.75 0 0 1 .74 1.3C15.72 16.78 13 15.15 13 12",
        )
    }

    val Checkmark: ImageVector by lazy {
        outline(
            "Fluent.CheckmarkRegular",
            "M4.53 12.97a.75.75 0 0 0-1.06 1.06l4.5 4.5c.3.3.77.3 1.06 0l11-11a.75.75 0 0 0-1.06-1.06L8.5 16.94z",
        )
    }

    private fun outline(
        name: String,
        pathData: String,
    ): ImageVector =
        ImageVector
            .Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .apply { addPath(pathData = PathParser().parsePathString(pathData).toNodes(), fill = SolidColor(Color.Black)) }
            .build()
}
