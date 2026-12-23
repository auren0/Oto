package com.metrolist.desktop.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toComposeImageBitmap
import java.awt.RenderingHints
import java.awt.Window
import java.awt.image.BufferedImage
import javax.imageio.ImageIO

private fun loadOtoLogo(): BufferedImage? =
    Thread
        .currentThread()
        .contextClassLoader
        .getResourceAsStream("logo.png")
        ?.use(ImageIO::read)

// Windows picks its title bar and taskbar icons from these, one per DPI scale.
private val windowIconSizes = intArrayOf(16, 20, 24, 32, 40, 48, 64, 96, 128, 256)

private fun BufferedImage.resized(size: Int): BufferedImage =
    BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB).also { target ->
        val graphics = target.createGraphics()
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
        graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
        graphics.drawImage(this, 0, 0, size, size, null)
        graphics.dispose()
    }

/** Scales down in halving steps: one pass from 512 px would alias the grooves and the character. */
internal fun BufferedImage.scaledToIcon(size: Int): BufferedImage {
    var current = this
    while (current.width / 2 >= size) current = current.resized(current.width / 2)
    return if (current.width == size) current else current.resized(size)
}

private val otoIconImages: List<BufferedImage> by lazy {
    loadOtoLogo()?.let { logo -> windowIconSizes.map { logo.scaledToIcon(it) } }.orEmpty()
}

/**
 * The Oto logo for title bars and taskbars, used instead of the theme-tinted icon so every window matches the
 * installed app. macOS takes its Dock icon from elsewhere.
 */
@Composable
internal fun rememberOtoWindowIcon(): Painter? =
    remember {
        loadOtoLogo()?.let { BitmapPainter(it.toComposeImageBitmap()) }
    }

/** Gives an AWT window the icon in every size, so Windows never scales one bitmap itself. */
internal fun setOtoWindowIcon(window: Window) {
    // Also runs while reporting a crash, where a broken resource must not hide the report.
    val _ = runCatching { if (otoIconImages.isNotEmpty()) window.iconImages = otoIconImages }
}
