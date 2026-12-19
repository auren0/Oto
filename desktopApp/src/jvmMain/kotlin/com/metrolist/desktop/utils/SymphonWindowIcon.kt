package com.metrolist.desktop.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toComposeImageBitmap
import com.metrolist.shared.utils.OsUtil
import java.awt.Frame
import java.awt.image.BufferedImage
import javax.imageio.ImageIO

private fun loadSymphonLogo(): BufferedImage? =
    Thread
        .currentThread()
        .contextClassLoader
        .getResourceAsStream("logo.png")
        ?.use(ImageIO::read)

/**
 * The Symphon logo for Windows title bars and the taskbar. The theme-tinted icon leaves its thin rings unreadable at
 * those sizes, and Compose reapplies it over the logo whenever the theme colour changes.
 */
@Composable
internal fun rememberSymphonWindowIcon(): Painter? =
    remember {
        if (!OsUtil.isWindows) return@remember null
        loadSymphonLogo()?.let { BitmapPainter(it.toComposeImageBitmap()) }
    }

/** For AWT windows created outside Compose. */
internal fun setSymphonWindowIcon(frame: Frame) {
    // Also runs while reporting a crash, where a broken resource must not hide the report.
    val _ = runCatching { loadSymphonLogo()?.let { frame.iconImage = it } }
}
