@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.shared.ui.screens.library

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.auth.hasSupportedYouTubeAuthCookie
import com.metrolist.shared.demo.DEMO_SERVICES
import com.metrolist.shared.demo.DemoSync
import com.metrolist.shared.demo.MusicService
import com.metrolist.shared.demo.ServiceLogo
import com.metrolist.shared.demo.demoPlaylists
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.collapse
import com.metrolist.shared.generated.resources.demo_badge
import com.metrolist.shared.generated.resources.demo_sync_in_progress
import com.metrolist.shared.generated.resources.demo_sync_minutes_ago
import com.metrolist.shared.generated.resources.demo_sync_not_signed_in
import com.metrolist.shared.generated.resources.expand
import com.metrolist.shared.generated.resources.filter_all
import com.metrolist.shared.generated.resources.history
import com.metrolist.shared.generated.resources.library_content_type
import com.metrolist.shared.generated.resources.library_playlist_count
import com.metrolist.shared.generated.resources.library_quick_access
import com.metrolist.shared.generated.resources.library_service_filter
import com.metrolist.shared.generated.resources.library_sync_failed
import com.metrolist.shared.generated.resources.library_sync_off
import com.metrolist.shared.generated.resources.library_synced
import com.metrolist.shared.generated.resources.menu_history
import com.metrolist.shared.generated.resources.youtube_music
import com.metrolist.shared.settings.HiddenLibraryItem
import com.metrolist.shared.settings.HiddenLibraryItemType
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.PlaylistCoverImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.motion.pressScale
import com.metrolist.shared.ui.motion.rememberUiMotion
import com.metrolist.shared.ui.screens.LibraryAutoPlaylist
import com.metrolist.shared.ui.utils.carouselScroll
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val TileShape = RoundedCornerShape(12.dp)
private val TileMinWidth = 180.dp
private const val MAX_TILE_COLUMNS = 6

/** Small caption that names the block below it, so shortcuts, content types and services read apart. */
@Composable
internal fun LibrarySectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp).semantics { heading() },
    )
}

@Composable
internal fun LibraryContentTypeLabel() = LibrarySectionLabel(stringResource(Res.string.library_content_type))

/** Shortcuts to the automatic collections and the listening history. */
@Composable
internal fun LibraryQuickAccess(
    playlists: List<LibraryAutoPlaylist>,
    showHistory: Boolean,
    onHistoryClick: () -> Unit,
    onPlaylistClick: (String) -> Unit,
    itemContainer: @Composable (HiddenLibraryItem, LibraryAutoPlaylist, () -> Unit, @Composable () -> Unit) -> Unit,
) {
    if (playlists.isEmpty() && !showHistory) return
    val motion = rememberUiMotion()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        LibrarySectionLabel(stringResource(Res.string.library_quick_access))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val columns = (maxWidth / TileMinWidth).toInt().coerceIn(2, MAX_TILE_COLUMNS)
            // A null entry is the history tile, which is not a playlist and has no menu.
            val tiles: List<LibraryAutoPlaylist?> =
                buildList {
                    addAll(playlists)
                    if (showHistory) add(minOf(2, size), null)
                }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                tiles.chunked(columns).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        row.forEach { playlist ->
                            Box(Modifier.weight(1f).pressScale(motion)) {
                                if (playlist == null) {
                                    QuickAccessTile(
                                        title = stringResource(Res.string.menu_history),
                                        subtitle = stringResource(Res.string.history),
                                        modifier = Modifier.clip(TileShape).clickable(onClick = onHistoryClick),
                                    ) { TileIcon(MetrolistIcons.Outlined.History) }
                                } else {
                                    val item =
                                        HiddenLibraryItem(
                                            HiddenLibraryItemType.AUTO,
                                            playlist.type,
                                            playlist.title,
                                            subtitle = playlist.subtitle,
                                        )
                                    itemContainer(item, playlist, { onPlaylistClick(playlist.type) }) {
                                        QuickAccessTile(playlist.title, playlist.badge ?: playlist.subtitle) {
                                            AutoPlaylistArtwork(playlist)
                                        }
                                    }
                                }
                            }
                        }
                        repeat(columns - row.size) { Box(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAccessTile(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    artwork: @Composable () -> Unit,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(TileShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .heightIn(min = 56.dp)
                .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        artwork()
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AutoPlaylistArtwork(playlist: LibraryAutoPlaylist) {
    // Only a cover the user picked is shown; the colorful built-in covers gave way to one themed icon style.
    val customCover = Settings.shared.collectionCovers[playlist.type]
    if (customCover != null) {
        PlaylistCoverImage(url = customCover, modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)))
    } else {
        TileIcon(playlist.icon)
    }
}

@Composable
private fun TileIcon(icon: ImageVector) {
    Box(
        Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

@Composable
internal fun serviceName(service: MusicService): String =
    stringResource(if (service == MusicService.YOUTUBE) Res.string.youtube_music else service.title)

/** Service filter; outlined chips with logos, unlike the filled content type buttons above it. */
@Composable
internal fun LibraryServiceFilter(
    selected: MusicService?,
    onSelect: (MusicService?) -> Unit,
) {
    if (!DEMO_SERVICES) return
    val scrollState = rememberScrollState()
    Column(Modifier.fillMaxWidth()) {
        LibrarySectionLabel(stringResource(Res.string.library_service_filter))
        Row(
            modifier = Modifier.fillMaxWidth().carouselScroll(scrollState).horizontalScroll(scrollState),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = selected == null,
                onClick = { onSelect(null) },
                label = { Text(stringResource(Res.string.filter_all)) },
            )
            MusicService.entries.forEach { service ->
                FilterChip(
                    selected = selected == service,
                    onClick = { onSelect(service) },
                    label = { Text(serviceName(service)) },
                    leadingIcon = { ServiceLogo(service, size = 18.dp) },
                )
            }
        }
    }
}

@Composable
internal fun youTubeSyncStatus(
    isLoading: Boolean,
    error: Boolean,
): String =
    stringResource(
        when {
            isLoading -> Res.string.demo_sync_in_progress
            !hasSupportedYouTubeAuthCookie(Settings.shared.innerTubeCookie) -> Res.string.demo_sync_not_signed_in
            !Settings.shared.ytmSync -> Res.string.library_sync_off
            error -> Res.string.library_sync_failed
            else -> Res.string.library_synced
        },
    )

@Composable
internal fun demoSyncStatus(service: MusicService): String {
    val playlists = demoPlaylists[service].orEmpty()
    return when {
        playlists.any { it.sync == DemoSync.IN_PROGRESS } -> {
            stringResource(Res.string.demo_sync_in_progress)
        }

        playlists.all { it.sync == DemoSync.SIGNED_OUT } -> {
            stringResource(Res.string.demo_sync_not_signed_in)
        }

        else -> {
            stringResource(Res.string.demo_sync_minutes_ago, playlists.maxOf { it.minutesAgo })
        }
    }
}

/** Collapsible header of one service's playlists. */
@Composable
internal fun LibraryServiceHeader(
    service: MusicService,
    count: Int,
    status: String,
    demo: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(TileShape)
                .clickable(
                    onClickLabel = stringResource(if (expanded) Res.string.collapse else Res.string.expand),
                    onClick = onToggle,
                ).padding(PaddingValues(horizontal = 4.dp, vertical = 8.dp)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ServiceLogo(service)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    serviceName(service),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (demo) {
                    Text(
                        stringResource(Res.string.demo_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier =
                            Modifier
                                .clip(MaterialTheme.shapes.small)
                                .background(MaterialTheme.colorScheme.tertiaryContainer)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                pluralStringResource(Res.plurals.library_playlist_count, count, count) + " • " + status,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val chevronRotation by animateFloatAsState(
            targetValue = if (expanded) 180f else 0f,
            animationSpec = rememberUiMotion().spec(),
            label = "serviceChevron",
        )
        Icon(
            MetrolistIcons.Outlined.KeyboardArrowDown,
            contentDescription = null,
            modifier = Modifier.graphicsLayer { rotationZ = chevronRotation },
        )
    }
}

/** The one empty state of the library: an icon, a sentence and, when there is something to do, a button. */
@Composable
internal fun LibraryEmptyState(
    icon: ImageVector,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 32.dp).height(200.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            message,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (actionLabel != null && onAction != null) {
            FilledTonalButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}
