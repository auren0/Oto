package com.metrolist.shared.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape

const val AUTO_PLAYLIST_ICON_PREFIX = "auto_playlist_icon_"
const val AUTO_PLAYLIST_ICON_LIKED = "auto_playlist_icon_liked"
const val AUTO_PLAYLIST_ICON_DOWNLOADED = "auto_playlist_icon_downloaded"
const val AUTO_PLAYLIST_ICON_TOP100 = "auto_playlist_icon_top100"
const val AUTO_PLAYLIST_ICON_UPLOADED = "auto_playlist_icon_uploaded"
const val AUTO_PLAYLIST_ICON_CACHED = "auto_playlist_icon_cached"
const val AUTO_PLAYLIST_ICON_HISTORY = "auto_playlist_icon_history"
const val AUTO_PLAYLIST_ICON_PODCASTS = "auto_playlist_icon_podcasts"
const val AUTO_PLAYLIST_ICON_EPISODES = "auto_playlist_icon_episodes"

fun String?.isAutoPlaylistIcon(): Boolean = this?.startsWith(AUTO_PLAYLIST_ICON_PREFIX) == true

/** The cover of a built-in collection, drawn from the theme so it matches the quick access tiles. */
@Composable
fun AutoPlaylistThumbnail(
    iconIdentifier: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
) {
    CollectionCoverArt(iconIdentifier, modifier, shape)
}
