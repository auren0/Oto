package com.metrolist.shared.demo

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * Service logos. YouTube, SoundCloud, Spotify, VK and Deezer paths come from Simple Icons (CC0 1.0;
 * Deezer from 9.0.0). Simple Icons has no Yandex Music mark, so that one is a plain stand-in shape.
 *
 * CC0 covers the drawings only, not the trademarks: check each service's brand guidelines before a
 * public release.
 */

/** The bare service logo in fixed brand colors; it never follows dynamic color. */
@Composable
fun ServiceLogo(
    service: MusicService,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    contentDescription: String? = null,
) {
    // Some brand colors are too pale for a light background, so those have a darker shade there.
    val light = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val logo = remember(service, light) { cachedLogo(service, light) }
    Icon(logo, contentDescription, modifier.size(size), tint = Color.Unspecified)
}

// Built once per service and shade, so list rows do not parse the path data again.
private val logoCache = arrayOfNulls<ImageVector>(MusicService.entries.size * 2)

private fun cachedLogo(
    service: MusicService,
    light: Boolean,
): ImageVector {
    val index = service.ordinal * 2 + if (light) 1 else 0
    return logoCache[index] ?: logo(service, light).also { logoCache[index] = it }
}

private fun logo(
    service: MusicService,
    light: Boolean,
): ImageVector {
    // The viewport is padded around the 24x24 paths to even out the visual weight of the marks.
    val padding =
        when (service) {
            MusicService.YOUTUBE, MusicService.SOUNDCLOUD -> 0f
            MusicService.DEEZER, MusicService.YANDEX -> 1f
            MusicService.SPOTIFY, MusicService.VK -> 2f
        }
    val builder =
        ImageVector.Builder(
            name = service.name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f + 2 * padding,
            viewportHeight = 24f + 2 * padding,
        )
    builder.addGroup(translationX = padding, translationY = padding)
    paths(service, light).forEach { (color, data) ->
        builder.addPath(
            pathData = addPathNodes(data),
            // Spotify waves and VK letters are holes in their containers.
            pathFillType =
                if (service == MusicService.SPOTIFY || service == MusicService.VK) {
                    PathFillType.EvenOdd
                } else {
                    PathFillType.NonZero
                },
            fill = SolidColor(color),
        )
    }
    builder.clearGroup()
    return builder.build()
}

private fun paths(
    service: MusicService,
    light: Boolean,
): List<Pair<Color, String>> =
    when (service) {
        MusicService.YOUTUBE -> {
            listOf(
                Color(0xFFFF0000) to
                    "M23.498 6.186a3.016 3.016 0 0 0-2.122-2.136C19.505 3.545 12 3.545 12 3.545s-7.505 0-9.377.505A3.017 " +
                    "3.017 0 0 0 .502 6.186C0 8.07 0 12 0 12s0 3.93.502 5.814a3.016 3.016 0 0 0 2.122 2.136c1.871.505 " +
                    "9.376.505 9.376.505s7.505 0 9.377-.505a3.015 3.015 0 0 0 2.122-2.136C24 15.93 24 12 24 " +
                    "12s0-3.93-.502-5.814zM9.545 15.568V8.432L15.818 12l-6.273 3.568z",
            )
        }

        MusicService.SOUNDCLOUD -> {
            listOf(
                Color(0xFFFF3300) to
                    "M23.999 14.165c-.052 1.796-1.612 3.169-3.4 3.169h-8.18a.68.68 0 0 1-.675-.683V7.862a.747.747 0 0 1 " +
                    ".452-.724s.75-.513 2.333-.513a5.364 5.364 0 0 1 2.763.755 5.433 5.433 0 0 1 2.57 3.54c.282-.08.574-.121" +
                    ".868-.12.884 0 1.73.358 2.347.992s.948 1.49.922 2.373ZM10.721 8.421c.247 2.98.427 5.697 0 8.672a.264.264 " +
                    "0 0 1-.53 0c-.395-2.946-.22-5.718 0-8.672a.264.264 0 0 1 .53 0ZM9.072 9.448c.285 2.659.37 4.986-.006 " +
                    "7.655a.277.277 0 0 1-.55 0c-.331-2.63-.256-5.02 0-7.655a.277.277 0 0 1 .556 0Zm-1.663-.257c.27 2.726.39 " +
                    "5.171 0 7.904a.266.266 0 0 1-.532 0c-.38-2.69-.257-5.21 0-7.904a.266.266 0 0 1 .532 0Zm-1.647.77a26.108 " +
                    "26.108 0 0 1-.008 7.147.272.272 0 0 1-.542 0 27.955 27.955 0 0 1 0-7.147.275.275 0 0 1 .55 0Zm-1.67 " +
                    "1.769c.421 1.865.228 3.5-.029 5.388a.257.257 0 0 1-.514 0c-.21-1.858-.398-3.549 0-5.389a.272.272 0 0 1 " +
                    ".543 0Zm-1.655-.273c.388 1.897.26 3.508-.01 5.412-.026.28-.514.283-.54 0-.244-1.878-.347-3.54-.01-5.412a" +
                    ".283.283 0 0 1 .56 0Zm-1.668.911c.4 1.268.257 2.292-.026 3.572a.257.257 0 0 1-.514 0c-.241-1.262-.354-2.312" +
                    "-.023-3.572a.283.283 0 0 1 .563 0Z",
            )
        }

        MusicService.SPOTIFY -> {
            listOf(
                (if (light) Color(0xFF148A3D) else Color(0xFF1DB954)) to
                    "M12 0C5.4 0 0 5.4 0 12s5.4 12 12 12 12-5.4 12-12S18.66 0 12 0z" +
                    "M17.521 17.34c-.24.359-.66.48-1.021.24-2.82-1.74-6.36-2.101-10.561-1.141-.418.122-.779-.179-.899-.539" +
                    "-.12-.421.18-.78.54-.9 4.56-1.021 8.52-.6 11.64 1.32.42.18.479.659.301 1.02zm1.44-3.3c-.301.42-.841.6" +
                    "-1.262.3-3.239-1.98-8.159-2.58-11.939-1.38-.479.12-1.02-.12-1.14-.6-.12-.48.12-1.021.6-1.141C9.6 9.9 15 " +
                    "10.561 18.72 12.84c.361.181.54.78.241 1.2zm.12-3.36C15.24 8.4 8.82 8.16 5.16 9.301c-.6.179-1.2-.181" +
                    "-1.38-.721-.18-.601.18-1.2.72-1.381 4.26-1.26 11.28-1.02 15.721 1.621.539.3.719 1.02.419 1.56-.299.421" +
                    "-1.02.599-1.559.3z",
            )
        }

        MusicService.DEEZER -> {
            listOf(
                Color(0xFF40AB5D) to "M18.81 4.16v3.03H24V4.16h-5.19z",
                Color(0xFF2D8FC4) to "M6.27 8.38v3.027h5.189V8.38h-5.19zm12.54 0v3.027H24V8.38h-5.19z",
                Color(0xFFB6358C) to
                    "M6.27 12.594v3.027h5.189v-3.027h-5.19zm6.271 0v3.027h5.19v-3.027h-5.19zm6.27 0v3.027H24v-3.027h-5.19z",
                (if (light) Color(0xFFB87708) else Color(0xFFF9AC19)) to
                    "M0 16.81v3.029h5.19v-3.03H0zm6.27 0v3.029h5.189v-3.03h-5.19zm6.271 0v3.029h5.19v-3.03h-5.19z" +
                    "M18.81 16.81v3.029H24v-3.03h-5.19Z",
            )
        }

        MusicService.YANDEX -> {
            listOf(
                (if (light) Color(0xFFA98300) else Color(0xFFFFCC00)) to
                    "M12 0l2.6 7.4L22 4.8l-4.6 6.3L24 14l-7.8.6L17.8 23 12 17.4 6.2 23l1.6-8.4L0 14l6.6-2.9L2 4.8l7.4 2.6z",
            )
        }

        MusicService.VK -> {
            listOf(
                Color(0xFF0077FF) to
                    "M8.316 0h7.368C22.408 0 24 1.592 24 8.316v7.368C24 22.408 22.408 24 15.684 24H8.316C1.592 24 0 22.408 " +
                    "0 15.684V8.316C0 1.592 1.592 0 8.316 0z" +
                    "M6.79 7.3H4.05c.13 6.24 3.25 9.99 8.72 9.99h.31v-3.57c2.01.2 3.53 1.67 4.14 3.57h2.84c-.78-2.84-2.83" +
                    "-4.41-4.11-5.01 1.28-.74 3.08-2.54 3.51-4.98h-2.58c-.56 1.98-2.22 3.78-3.8 3.95V7.3H10.5v6.92c-1.6-.4" +
                    "-3.62-2.34-3.71-6.92Z",
            )
        }
    }
