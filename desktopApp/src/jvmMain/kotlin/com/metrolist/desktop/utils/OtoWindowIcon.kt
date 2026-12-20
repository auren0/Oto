package com.metrolist.desktop.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toComposeImageBitmap
import java.awt.Frame
import java.awt.image.BufferedImage
import javax.imageio.ImageIO

private fun loadOtoLogo(): BufferedImage? =
    Thread
        .currentThread()
        .contextClassLoader
        .getResourceAsStream("logo.png")
        ?.use(ImageIO::read)

/**
 * The Oto logo for title bars and taskbars, used instead of the theme-tinted icon so every window matches the
 * installed app. macOS takes its Dock icon from elsewhere.
 */
@Composable
internal fun rememberOtoWindowIcon(): Painter? =
    remember {
        loadOtoLogo()?.let { BitmapPainter(it.toComposeImageBitmap()) }
    }

/** For AWT windows created outside Compose. */
internal fun setOtoWindowIcon(frame: Frame) {
    // Also runs while reporting a crash, where a broken resource must not hide the report.
    val _ = runCatching { loadOtoLogo()?.let { frame.iconImage = it } }
}
