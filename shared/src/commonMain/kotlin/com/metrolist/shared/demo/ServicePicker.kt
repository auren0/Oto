@file:OptIn(ExperimentalMaterial3Api::class)

package com.metrolist.shared.demo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.demo_badge
import com.metrolist.shared.generated.resources.search_services
import com.metrolist.shared.ui.components.DropdownMenu
import com.metrolist.shared.ui.components.ModalBottomSheet
import com.metrolist.shared.ui.navigation.LocalUseDesktopUi
import org.jetbrains.compose.resources.stringResource

/** Round button showing the current search service; opens a sheet on phones and a menu on desktop. */
@Composable
fun SearchServiceButton(modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    val selected = selectedSearchServices()
    val desktop = LocalUseDesktopUi.current
    Box(modifier) {
        FilledTonalIconButton(onClick = { open = true }, modifier = Modifier.size(if (desktop) 40.dp else 48.dp)) {
            Icon(
                selected.first().icon,
                contentDescription = stringResource(Res.string.search_services),
                modifier = Modifier.size(20.dp),
            )
        }
        if (desktop) {
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                Column(Modifier.width(280.dp)) {
                    ServiceOptions(selected)
                }
            }
        } else if (open) {
            ModalBottomSheet(onDismissRequest = { open = false }) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
                    Text(
                        stringResource(Res.string.search_services),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                    )
                    ServiceOptions(selected)
                }
            }
        }
    }
}

@Composable
private fun ServiceOptions(selected: List<MusicService>) {
    MusicService.entries.forEach { service ->
        val checked = service in selected
        // The last remaining service cannot be turned off.
        val enabled = !checked || selected.size > 1
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .toggleable(value = checked, enabled = enabled, role = Role.Checkbox) { toggleSearchService(service) }
                    .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(service.icon, contentDescription = null, modifier = Modifier.size(24.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(service.title), style = MaterialTheme.typography.bodyLarge)
                if (service != MusicService.YOUTUBE) {
                    Text(
                        stringResource(Res.string.demo_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
        }
    }
}
