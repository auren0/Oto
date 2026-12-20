@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.shared.connect

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.demo.MusicService
import com.metrolist.shared.demo.ServiceLogo
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.account_sign_in
import com.metrolist.shared.generated.resources.connect
import com.metrolist.shared.generated.resources.connections_card_description
import com.metrolist.shared.generated.resources.connections_connect_unavailable
import com.metrolist.shared.generated.resources.connections_details
import com.metrolist.shared.generated.resources.connections_disconnect
import com.metrolist.shared.generated.resources.connections_disconnect_unavailable
import com.metrolist.shared.generated.resources.connections_feature_playlists
import com.metrolist.shared.generated.resources.connections_feature_playlists_description
import com.metrolist.shared.generated.resources.connections_feature_search
import com.metrolist.shared.generated.resources.connections_feature_search_description
import com.metrolist.shared.generated.resources.connections_feature_sync
import com.metrolist.shared.generated.resources.connections_feature_sync_description
import com.metrolist.shared.generated.resources.connections_intro
import com.metrolist.shared.generated.resources.connections_last_sync
import com.metrolist.shared.generated.resources.connections_last_sync_never
import com.metrolist.shared.generated.resources.connections_manage
import com.metrolist.shared.generated.resources.connections_status_connected
import com.metrolist.shared.generated.resources.connections_status_not_connected
import com.metrolist.shared.generated.resources.connections_sync_playlists
import com.metrolist.shared.generated.resources.connections_youtube_music
import com.metrolist.shared.generated.resources.demo_badge
import com.metrolist.shared.generated.resources.demo_sync_minutes_ago
import com.metrolist.shared.ui.components.AppSnackbarHost
import com.metrolist.shared.ui.components.ExpressiveSwitch
import com.metrolist.shared.ui.icons.MetrolistIcons
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

private val CardMinWidth = 340.dp
private val ContentMaxWidth = 1080.dp
private val ScreenPadding = 16.dp
private val CardSpacing = 12.dp
private const val DEMO_SYNC_MINUTES = 5

private enum class ConnectionStatus { CONNECTED, NOT_CONNECTED, DEMO }

/**
 * Design preview of the connected services. Only the YouTube Music status and its main button are
 * real; everything else is demo state that is never stored.
 */
@Composable
fun ConnectionsScreen(
    youTube: YouTubeAccountActions?,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val showDemoMessage: (StringResource) -> Unit = { message ->
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(getString(message))
        }
    }
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Adaptive(CardMinWidth),
            modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxSize(),
            contentPadding =
                PaddingValues(
                    start = ScreenPadding,
                    top = CardSpacing,
                    end = ScreenPadding,
                    bottom = ScreenPadding + bottomPadding,
                ),
            horizontalArrangement = Arrangement.spacedBy(CardSpacing),
            verticalItemSpacing = CardSpacing,
        ) {
            item(key = "intro", span = StaggeredGridItemSpan.FullLine) {
                Text(
                    stringResource(Res.string.connections_intro),
                    modifier = Modifier.padding(horizontal = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(MusicService.entries, key = { it.name }) { service ->
                val account = youTube.takeIf { service == MusicService.YOUTUBE }
                val status =
                    when {
                        service != MusicService.YOUTUBE -> ConnectionStatus.DEMO
                        account?.isSignedIn == true -> ConnectionStatus.CONNECTED
                        else -> ConnectionStatus.NOT_CONNECTED
                    }
                ServiceCard(
                    service = service,
                    status = status,
                    buttonLabel =
                        stringResource(
                            when {
                                status == ConnectionStatus.CONNECTED -> Res.string.connections_manage
                                account != null -> Res.string.account_sign_in
                                else -> Res.string.connect
                            },
                        ),
                    onButtonClick = {
                        when {
                            account == null -> showDemoMessage(Res.string.connections_connect_unavailable)
                            account.isSignedIn -> account.onManage()
                            else -> account.onSignIn()
                        }
                    },
                    onDisconnect = { showDemoMessage(Res.string.connections_disconnect_unavailable) },
                )
            }
        }
        AppSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = bottomPadding))
    }
}

@Composable
private fun ServiceCard(
    service: MusicService,
    status: ConnectionStatus,
    buttonLabel: String,
    onButtonClick: () -> Unit,
    onDisconnect: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    var expanded by rememberSaveable { mutableStateOf(false) }
    var syncPlaylists by rememberSaveable { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        if (expanded) 180f else 0f,
        MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "connectionCardChevron",
    )
    val title =
        stringResource(if (service == MusicService.YOUTUBE) Res.string.connections_youtube_music else service.title)

    Surface(shape = RoundedCornerShape(24.dp), color = colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable(
                            role = Role.Button,
                            onClickLabel = stringResource(Res.string.connections_details),
                        ) { expanded = !expanded }
                        .padding(ScreenPadding),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ServiceLogo(service, size = 40.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    StatusChip(status)
                }
                Icon(
                    MetrolistIcons.Outlined.KeyboardArrowDown,
                    contentDescription = stringResource(Res.string.connections_details),
                    modifier = Modifier.rotate(chevronRotation),
                    tint = colorScheme.onSurfaceVariant,
                )
            }
            Column(
                Modifier.padding(start = ScreenPadding, end = ScreenPadding, bottom = ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(CardSpacing),
            ) {
                Text(
                    stringResource(Res.string.connections_card_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                )
                DisableSelection {
                    if (status == ConnectionStatus.CONNECTED) {
                        FilledTonalButton(onClick = onButtonClick, modifier = Modifier.fillMaxWidth(), shapes = ButtonDefaults.shapes()) {
                            Text(buttonLabel)
                        }
                    } else {
                        Button(onClick = onButtonClick, modifier = Modifier.fillMaxWidth(), shapes = ButtonDefaults.shapes()) {
                            Text(buttonLabel)
                        }
                    }
                }
                AnimatedVisibility(visible = expanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(CardSpacing)) {
                        HorizontalDivider(color = colorScheme.outlineVariant)
                        FeatureRow(
                            MetrolistIcons.Outlined.Search,
                            stringResource(Res.string.connections_feature_search),
                            stringResource(Res.string.connections_feature_search_description),
                        )
                        FeatureRow(
                            MetrolistIcons.AutoMirrored.Outlined.QueueMusic,
                            stringResource(Res.string.connections_feature_playlists),
                            stringResource(Res.string.connections_feature_playlists_description),
                        )
                        FeatureRow(
                            MetrolistIcons.Outlined.Sync,
                            stringResource(Res.string.connections_feature_sync),
                            stringResource(Res.string.connections_feature_sync_description),
                        )
                        HorizontalDivider(color = colorScheme.outlineVariant)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                stringResource(Res.string.connections_sync_playlists),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            ExpressiveSwitch(checked = syncPlaylists, onCheckedChange = { syncPlaylists = it })
                        }
                        Column {
                            Text(stringResource(Res.string.connections_last_sync), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                if (status == ConnectionStatus.CONNECTED) {
                                    stringResource(Res.string.demo_sync_minutes_ago, DEMO_SYNC_MINUTES)
                                } else {
                                    stringResource(Res.string.connections_last_sync_never)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(
                            onClick = onDisconnect,
                            modifier = Modifier.align(Alignment.End),
                            colors = ButtonDefaults.textButtonColors(contentColor = colorScheme.error),
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(stringResource(Res.string.connections_disconnect))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusChip(status: ConnectionStatus) {
    val colorScheme = MaterialTheme.colorScheme
    val (label, container, content) =
        when (status) {
            ConnectionStatus.CONNECTED -> {
                Triple(Res.string.connections_status_connected, colorScheme.primaryContainer, colorScheme.onPrimaryContainer)
            }

            ConnectionStatus.NOT_CONNECTED -> {
                Triple(Res.string.connections_status_not_connected, colorScheme.surfaceContainerHighest, colorScheme.onSurfaceVariant)
            }

            ConnectionStatus.DEMO -> {
                Triple(Res.string.demo_badge, colorScheme.tertiaryContainer, colorScheme.onTertiaryContainer)
            }
        }
    Surface(shape = CircleShape, color = container, contentColor = content) {
        Text(
            stringResource(label),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
private fun FeatureRow(
    icon: ImageVector,
    title: String,
    description: String,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
