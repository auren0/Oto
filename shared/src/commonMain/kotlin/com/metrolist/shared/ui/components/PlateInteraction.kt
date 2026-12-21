package com.metrolist.shared.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.metrolist.shared.ui.motion.rememberUiMotion

/** Space between the edge of a section header's plate and its text or arrow. */
val SectionPlateInset = 16.dp

private const val HOVER_ALPHA = 0.08f
private const val PRESSED_ALPHA = 0.12f

/**
 * One plate for a clickable row: the shape clips first, so the background, the hover and press tint and the ripple all
 * share the same bounds, and only then does the content get its padding. Put the size modifiers (height, width) before
 * this one and the inner padding after it.
 */
@Composable
fun Modifier.plateInteraction(
    shape: Shape,
    onClick: () -> Unit,
    enabled: Boolean = true,
    role: Role? = Role.Button,
    onClickLabel: String? = null,
    restColor: Color = Color.Transparent,
): Modifier {
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val pressed by source.collectIsPressedAsState()
    val tint = MaterialTheme.colorScheme.onSurface
    val target =
        when {
            !enabled -> Color.Transparent
            pressed -> tint.copy(alpha = PRESSED_ALPHA)
            hovered -> tint.copy(alpha = HOVER_ALPHA)
            else -> Color.Transparent
        }
    val overlay by animateColorAsState(target, rememberUiMotion().color, label = "plateOverlay")
    return this
        .clip(shape)
        .background(restColor)
        .background(overlay)
        .hoverable(source, enabled)
        .clickable(
            interactionSource = source,
            indication = ripple(),
            enabled = enabled,
            role = role,
            onClickLabel = onClickLabel,
            onClick = onClick,
        )
}
