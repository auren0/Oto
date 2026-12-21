package com.metrolist.shared.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.logo
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.motion.UiMotionDefaults
import com.metrolist.shared.ui.motion.rememberUiMotion
import org.jetbrains.compose.resources.painterResource

@Composable
fun PlaylistCoverImage(
    playlist: PlaylistItem,
    modifier: Modifier = Modifier,
) {
    PlaylistCoverImage(
        url = libraryArtwork(playlist.id, playlist.thumbnail, playlist.customThumbnail),
        modifier = modifier,
    )
}

/**
 * A playlist cover. Without an image it draws the themed placeholder cover, not the app logo, and a change of [url]
 * cross-fades from the old cover to the new one.
 */
@Composable
fun PlaylistCoverImage(
    url: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    previewUrl: String? = null,
) {
    val motion = rememberUiMotion()
    Crossfade(
        targetState = url,
        modifier = modifier.background(MaterialTheme.colorScheme.secondaryContainer),
        animationSpec = motion.spec<Float>(UiMotionDefaults.STANDARD_MILLIS),
        label = "playlistCover",
    ) { cover ->
        if (cover.isAutoPlaylistIcon()) {
            AutoPlaylistThumbnail(cover, Modifier.fillMaxSize())
        } else if (!cover.isNullOrBlank()) {
            AsyncImage(
                url = cover,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale,
                error = painterResource(Res.drawable.logo),
                previewUrl = previewUrl,
            )
        } else {
            CollectionCoverArt(PLAYLIST_PLACEHOLDER_ID, Modifier.fillMaxSize())
        }
    }
}
