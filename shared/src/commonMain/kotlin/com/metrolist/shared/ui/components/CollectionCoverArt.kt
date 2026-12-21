package com.metrolist.shared.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import com.metrolist.shared.ui.icons.MetrolistIcons

/** Identifier of the placeholder cover of a playlist that has no track with artwork yet. */
const val PLAYLIST_PLACEHOLDER_ID = "playlist_placeholder"

private enum class CoverTone { Primary, Secondary, Tertiary }

private fun CoverTone.container(colors: ColorScheme): Color =
    when (this) {
        CoverTone.Primary -> colors.primaryContainer
        CoverTone.Secondary -> colors.secondaryContainer
        CoverTone.Tertiary -> colors.tertiaryContainer
    }

private fun CoverTone.onContainer(colors: ColorScheme): Color =
    when (this) {
        CoverTone.Primary -> colors.onPrimaryContainer
        CoverTone.Secondary -> colors.onSecondaryContainer
        CoverTone.Tertiary -> colors.onTertiaryContainer
    }

private class CoverStyle(
    val icon: ImageVector,
    val start: CoverTone,
    val end: CoverTone,
)

private val CoverStyles: Map<String, CoverStyle> by lazy {
    mapOf(
        AUTO_PLAYLIST_ICON_LIKED to CoverStyle(MetrolistIcons.Outlined.FavoriteBorder, CoverTone.Primary, CoverTone.Tertiary),
        AUTO_PLAYLIST_ICON_DOWNLOADED to CoverStyle(MetrolistIcons.Outlined.Download, CoverTone.Tertiary, CoverTone.Primary),
        AUTO_PLAYLIST_ICON_TOP100 to CoverStyle(MetrolistIcons.AutoMirrored.Outlined.TrendingUp, CoverTone.Primary, CoverTone.Secondary),
        AUTO_PLAYLIST_ICON_CACHED to CoverStyle(MetrolistIcons.Outlined.Cached, CoverTone.Secondary, CoverTone.Tertiary),
        AUTO_PLAYLIST_ICON_UPLOADED to CoverStyle(MetrolistIcons.Outlined.CloudUpload, CoverTone.Tertiary, CoverTone.Secondary),
        AUTO_PLAYLIST_ICON_HISTORY to CoverStyle(MetrolistIcons.Outlined.History, CoverTone.Secondary, CoverTone.Primary),
        AUTO_PLAYLIST_ICON_PODCASTS to CoverStyle(MetrolistIcons.Outlined.Podcasts, CoverTone.Tertiary, CoverTone.Primary),
        AUTO_PLAYLIST_ICON_EPISODES to CoverStyle(MetrolistIcons.Outlined.Podcasts, CoverTone.Tertiary, CoverTone.Secondary),
    )
}

private val PlaylistStyle: CoverStyle by lazy {
    CoverStyle(MetrolistIcons.AutoMirrored.Outlined.QueueMusic, CoverTone.Secondary, CoverTone.Primary)
}

/** Whether [identifier] names a collection or placeholder cover that [CollectionCoverArt] draws itself. */
fun hasCollectionCoverArt(identifier: String?): Boolean =
    identifier != null && (identifier in CoverStyles || identifier == PLAYLIST_PLACEHOLDER_ID)

/**
 * A cover drawn from the theme: a diagonal gradient between two container colors with one large icon. It follows the
 * light and dark themes and dynamic colors, and the quick access tiles use the same drawing at a smaller size.
 * An unknown [identifier] draws the playlist placeholder.
 */
@Composable
fun CollectionCoverArt(
    identifier: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    iconFraction: Float = 0.5f,
) {
    val style = remember(identifier) { identifier?.let { CoverStyles[it] } ?: PlaylistStyle }
    val colors = MaterialTheme.colorScheme
    val start = style.start.container(colors)
    val end = style.end.container(colors)
    val content = style.start.onContainer(colors)
    val brush = remember(start, end) { Brush.linearGradient(listOf(start, end)) }
    BoxWithConstraints(
        modifier = modifier.clip(shape).background(brush),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = style.icon,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(minOf(maxWidth, maxHeight) * iconFraction),
        )
    }
}
