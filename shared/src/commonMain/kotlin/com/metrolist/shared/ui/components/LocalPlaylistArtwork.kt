package com.metrolist.shared.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * The cover of a local playlist without a picture of its own: the artwork of its first track that has one, in the
 * playlist's order, or the themed placeholder while there is none. A change of cover cross-fades.
 */
@Composable
fun LocalPlaylistArtwork(
    thumbnails: List<String>,
    modifier: Modifier = Modifier,
) {
    PlaylistCoverImage(thumbnails.firstOrNull(), modifier)
}
