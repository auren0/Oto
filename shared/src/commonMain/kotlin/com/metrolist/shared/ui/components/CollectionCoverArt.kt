package com.metrolist.shared.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import com.metrolist.shared.ui.icons.MetrolistIcons

/** Identifier of the placeholder cover of a playlist that has no track with artwork yet. */
const val PLAYLIST_PLACEHOLDER_ID = "playlist_placeholder"

private val CoverIcons: Map<String, ImageVector> by lazy {
    mapOf(
        AUTO_PLAYLIST_ICON_LIKED to MetrolistIcons.Outlined.FavoriteBorder,
        AUTO_PLAYLIST_ICON_DOWNLOADED to MetrolistIcons.Outlined.Download,
        AUTO_PLAYLIST_ICON_TOP100 to MetrolistIcons.AutoMirrored.Outlined.TrendingUp,
        AUTO_PLAYLIST_ICON_CACHED to MetrolistIcons.Outlined.Cached,
        AUTO_PLAYLIST_ICON_UPLOADED to MetrolistIcons.Outlined.CloudUpload,
        AUTO_PLAYLIST_ICON_HISTORY to MetrolistIcons.Outlined.History,
        AUTO_PLAYLIST_ICON_PODCASTS to MetrolistIcons.Outlined.Podcasts,
        AUTO_PLAYLIST_ICON_EPISODES to MetrolistIcons.Outlined.Podcasts,
    )
}

/** Whether [identifier] names a collection or placeholder cover that [CollectionCoverArt] draws itself. */
fun hasCollectionCoverArt(identifier: String?): Boolean =
    identifier != null && (identifier in CoverIcons || identifier == PLAYLIST_PLACEHOLDER_ID)

/**
 * A cover drawn from the theme: one large icon on a flat container color, the same pair for every collection. It follows
 * the light and dark themes and dynamic colors, and the quick access tiles use the same drawing at a smaller size.
 * An unknown [identifier] draws the playlist placeholder.
 */
@Composable
fun CollectionCoverArt(
    identifier: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    iconFraction: Float = 0.5f,
) {
    val icon = identifier?.let { CoverIcons[it] } ?: MetrolistIcons.AutoMirrored.Outlined.QueueMusic
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(
        modifier = modifier.clip(shape).background(colors.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.onPrimaryContainer,
            modifier = Modifier.size(minOf(maxWidth, maxHeight) * iconFraction),
        )
    }
}
