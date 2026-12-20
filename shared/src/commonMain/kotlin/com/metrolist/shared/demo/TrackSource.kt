package com.metrolist.shared.demo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.track_source_description
import com.metrolist.shared.settings.Settings
import org.jetbrains.compose.resources.stringResource

/**
 * The service a track comes from. Real tracks are all YouTube today; with [DEMO_SERVICES] the other services are
 * assigned from the id so lists show a mix. Replace the body once tracks carry a real source.
 */
fun sourceOfTrack(id: String): MusicService {
    if (!DEMO_SERVICES) return MusicService.YOUTUBE
    // String.hashCode is specified identically on every platform, so the pick survives restarts.
    val entries = MusicService.entries
    return entries[(id.hashCode() and Int.MAX_VALUE) % entries.size]
}

private val LabelGap = 4.dp

/** A service logo, optionally with the service name beside it. */
@Composable
fun ServiceBadge(
    service: MusicService,
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
    showLabel: Boolean = false,
    labelStyle: TextStyle = MaterialTheme.typography.labelMedium,
    labelColor: Color = LocalContentColor.current,
) {
    val name = stringResource(service.title)
    val description = stringResource(Res.string.track_source_description, name)
    if (showLabel) {
        Row(
            modifier = modifier.clearAndSetSemantics { contentDescription = description },
            horizontalArrangement = Arrangement.spacedBy(LabelGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ServiceLogo(service, size = size)
            Text(text = name, style = labelStyle, color = labelColor, maxLines = 1)
        }
    } else {
        ServiceLogo(service, modifier.semantics { contentDescription = description }, size = size)
    }
}

/**
 * The source badge of a track row: logo only, sized to sit in a subtitle line, followed by a gap so the next text is
 * not pushed around. Draws nothing when the setting is off.
 */
@Composable
fun TrackSourceBadge(
    trackId: String,
    modifier: Modifier = Modifier,
    showLabel: Boolean = false,
    size: Dp = 14.dp,
    labelStyle: TextStyle = MaterialTheme.typography.labelMedium,
    labelColor: Color = LocalContentColor.current,
) {
    if (!DEMO_SERVICES || !Settings.shared.showTrackService) return
    val service = remember(trackId) { sourceOfTrack(trackId) }
    ServiceBadge(
        service = service,
        modifier = modifier.offset(y = 1.dp).padding(end = if (showLabel) 6.dp else 4.dp),
        size = size,
        showLabel = showLabel,
        labelStyle = labelStyle,
        labelColor = labelColor,
    )
}
