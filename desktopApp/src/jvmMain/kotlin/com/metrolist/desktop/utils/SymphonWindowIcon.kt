package com.metrolist.desktop.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toComposeImageBitmap
import com.metrolist.shared.utils.OsUtil
import javax.imageio.ImageIO

/**
 * The Symphon logo for the Windows title bar and taskbar. The theme-tinted icon leaves its thin rings unreadable at
 * those sizes, and Compose reapplies it over the logo whenever the theme colour changes.
 */
@Composable
internal fun rememberSymphonWindowIcon(): Painter? =
    remember {
        if (!OsUtil.isWindows) return@remember null
        Thread
            .currentThread()
            .contextClassLoader
            .getResourceAsStream("logo.png")
            ?.use(ImageIO::read)
            ?.let { BitmapPainter(it.toComposeImageBitmap()) }
    }
