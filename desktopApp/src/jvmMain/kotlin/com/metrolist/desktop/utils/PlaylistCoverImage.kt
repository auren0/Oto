package com.metrolist.desktop.utils

import org.jetbrains.skia.Codec
import org.jetbrains.skia.Data
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect
import org.jetbrains.skia.SamplingMode
import org.jetbrains.skia.Surface
import java.io.File
import org.jetbrains.skia.Image as SkiaImage

internal const val MAX_PLAYLIST_COVER_BYTES = 16 * 1024 * 1024
private const val MAX_PLAYLIST_COVER_PIXELS = 16_777_216L

internal val playlistCoverExtensions = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "ico", "wbmp", "avif", "heif", "heic", "dng")

internal fun readPlaylistCover(file: File): ByteArray {
    val bytes = file.inputStream().use { it.readNBytes(MAX_PLAYLIST_COVER_BYTES + 1) }
    require(bytes.size <= MAX_PLAYLIST_COVER_BYTES)
    Data.makeFromBytes(bytes).use { data ->
        Codec.makeFromData(data).use { codec ->
            val info = codec.imageInfo
            require(info.width > 0 && info.height > 0 && info.width.toLong() * info.height <= MAX_PLAYLIST_COVER_PIXELS)
        }
    }
    return bytes
}

private const val PLAYLIST_COVER_SIZE = 1024

/** Reads an image and returns its centered square as a JPEG of at most 1024 px. */
internal fun readSquarePlaylistCover(file: File): ByteArray =
    SkiaImage.makeFromEncoded(readPlaylistCover(file)).use { image ->
        val side = minOf(image.width, image.height)
        val target = minOf(side, PLAYLIST_COVER_SIZE)
        val left = (image.width - side) / 2f
        val top = (image.height - side) / 2f
        Surface.makeRasterN32Premul(target, target).use { surface ->
            Paint().use { paint ->
                paint.isAntiAlias = true
                surface.canvas.drawImageRect(
                    image,
                    Rect.makeXYWH(left, top, side.toFloat(), side.toFloat()),
                    Rect.makeWH(target.toFloat(), target.toFloat()),
                    SamplingMode.LINEAR,
                    paint,
                    true,
                )
            }
            surface.makeImageSnapshot().use { snapshot ->
                checkNotNull(snapshot.encodeToData(EncodedImageFormat.JPEG, 90)).use { data -> data.bytes }
            }
        }
    }
