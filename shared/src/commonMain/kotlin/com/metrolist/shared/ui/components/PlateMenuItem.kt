package com.metrolist.shared.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.ui.icons.MenuOutlineIcons
import com.metrolist.shared.ui.icons.MetrolistIcons

/** The outline twin of a player control glyph, so a menu never mixes filled and outline icons. */
fun menuOutlineIcon(icon: ImageVector): ImageVector =
    when (icon) {
        MetrolistIcons.Filled.Movie -> MenuOutlineIcons.VideoClip
        MetrolistIcons.Filled.PictureInPicture -> MenuOutlineIcons.PictureInPicture
        MetrolistIcons.Default.ClosedCaption -> MenuOutlineIcons.ClosedCaption
        MetrolistIcons.Filled.Devices -> MetrolistIcons.Outlined.Devices
        MetrolistIcons.Filled.Cast -> MetrolistIcons.Outlined.Cast
        MetrolistIcons.Filled.Fullscreen -> MetrolistIcons.Outlined.Fullscreen
        MetrolistIcons.Filled.FullscreenExit -> MetrolistIcons.Outlined.FullscreenExit
        MetrolistIcons.Default.Lyrics -> MetrolistIcons.Outlined.Lyrics
        else -> icon
    }

val PlateMenuItemShape: Shape = RoundedCornerShape(12.dp)
private val PlateMenuItemHeight = 48.dp
private val PlateMenuItemIconSize = 24.dp

/**
 * A menu entry that owns its whole look. The shape clips first, then come the background, the hover and press tint and
 * the ripple, so they all fill exactly the same rounded rectangle; the padding sits inside. Every entry has the same
 * height, the same margins and a 24dp icon, with the text centred vertically.
 *
 * [restColor] is the entry's background at rest; leave it transparent when the menu surface already provides it.
 */
@Composable
fun PlateMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    shape: Shape = PlateMenuItemShape,
    restColor: Color = Color.Transparent,
    trailing: @Composable (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val contentColor = if (selected) colors.primary else colors.onSurface
    val iconColor = if (selected) colors.primary else colors.onSurfaceVariant
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = PlateMenuItemHeight)
                .alpha(if (enabled) 1f else 0.38f)
                .plateInteraction(
                    shape = shape,
                    onClick = onClick,
                    enabled = enabled,
                    role = Role.Button,
                    restColor = restColor,
                ).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(PlateMenuItemIconSize))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = contentColor,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            CompositionLocalProvider(LocalContentColor provides contentColor, content = { trailing() })
        }
    }
}
