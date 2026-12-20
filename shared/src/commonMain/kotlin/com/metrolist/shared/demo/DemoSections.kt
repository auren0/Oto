package com.metrolist.shared.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.demo_badge
import com.metrolist.shared.generated.resources.demo_sync_in_progress
import com.metrolist.shared.generated.resources.demo_sync_minutes_ago
import com.metrolist.shared.generated.resources.demo_sync_not_signed_in
import com.metrolist.shared.model.SearchFilter
import com.metrolist.shared.ui.components.ListItemPadding
import com.metrolist.shared.ui.components.listRowBleed
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.navigation.ContentMaxWidth
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/** One made-up result section per selected service that has no real search yet. */
internal fun LazyListScope.demoSearchSections(
    services: List<MusicService>,
    filter: SearchFilter?,
) {
    if (!DEMO_SERVICES) return
    val results =
        when (filter) {
            null -> demoResults
            SearchFilter.SONG -> demoResults.filter { it.kind == DemoKind.TRACK }
            SearchFilter.ALBUM -> demoResults.filter { it.kind == DemoKind.ALBUM }
            SearchFilter.ARTIST -> demoResults.filter { it.kind == DemoKind.ARTIST }
            SearchFilter.FEATURED_PLAYLIST, SearchFilter.COMMUNITY_PLAYLIST -> demoResults.filter { it.kind == DemoKind.PLAYLIST }
            else -> emptyList()
        }
    if (results.isEmpty()) return
    services.filter { it != MusicService.YOUTUBE }.forEach { service ->
        item(key = "demo_search_${service.name}") {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    ServiceSectionHeader(service, demo = true)
                    results.forEach { result ->
                        DemoRow(MetrolistIcons.Outlined.MusicNote, result.title, result.subtitle)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ServiceSectionHeader(
    service: MusicService,
    demo: Boolean,
    title: String = stringResource(service.title),
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ServiceLogo(service)
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        if (demo) {
            Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.tertiaryContainer) {
                Text(
                    stringResource(Res.string.demo_badge),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
    }
}

/** Demo playlists of one service; tapping one only says that it is a demo. */
@Composable
internal fun DemoPlaylistRows(playlists: List<DemoPlaylist>) {
    var clicks by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxWidth()) {
        playlists.forEach { playlist ->
            val status =
                when (playlist.sync) {
                    DemoSync.RECENT -> stringResource(Res.string.demo_sync_minutes_ago, playlist.minutesAgo)
                    DemoSync.IN_PROGRESS -> stringResource(Res.string.demo_sync_in_progress)
                    DemoSync.SIGNED_OUT -> stringResource(Res.string.demo_sync_not_signed_in)
                }
            DemoRow(MetrolistIcons.AutoMirrored.Filled.QueueMusic, playlist.title, status, onClick = { clicks++ })
        }
    }
    DemoMessage(clicks)
}

/** Demo tracks, albums or artists of one service in the library. */
@Composable
internal fun DemoResultRows(
    service: MusicService,
    results: List<DemoResult>,
) {
    Column(Modifier.fillMaxWidth()) {
        ServiceSectionHeader(service, demo = true)
        results.forEach { result ->
            DemoRow(MetrolistIcons.Outlined.MusicNote, result.title, result.subtitle)
        }
    }
}

@Composable
private fun DemoRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier =
            Modifier
                .listRowBleed()
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .clip(RoundedCornerShape(12.dp))
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(ListItemPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            subtitle?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun DemoMessage(clicks: Int) {
    var shown by remember { mutableIntStateOf(0) }
    LaunchedEffect(clicks) {
        shown = clicks
        delay(1500)
        shown = 0
    }
    if (shown == 0) return
    Popup(popupPositionProvider = WindowBottomCenter, properties = PopupProperties(focusable = false)) {
        Snackbar(Modifier.padding(bottom = 96.dp).widthIn(max = 240.dp)) {
            Text(stringResource(Res.string.demo_badge))
        }
    }
}

private object WindowBottomCenter : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ) = IntOffset((windowSize.width - popupContentSize.width) / 2, windowSize.height - popupContentSize.height)
}
