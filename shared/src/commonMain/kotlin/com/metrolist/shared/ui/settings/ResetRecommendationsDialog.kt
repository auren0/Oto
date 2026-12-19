@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@file:Suppress("FunctionName", "ktlint:standard:no-wildcard-imports")

package com.metrolist.shared.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.generated.resources.*
import com.metrolist.shared.recommendations.RecommendationReset
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.state.GlobalYouTubeRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

private const val YOUTUBE_ACTIVITY_URL = "https://myactivity.google.com/product/youtube"

private enum class ResetStep { CONFIRM, RUNNING, DONE, FAILED }

@Composable
internal fun ResetRecommendationsDialog(
    database: MusicDatabase,
    onBackup: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    var step by remember { mutableStateOf(ResetStep.CONFIRM) }
    var skipAccountHistory by remember { mutableStateOf(true) }
    val syncsAccount =
        remember { Settings.shared.ytmSync && GlobalYouTubeRepository.instance.isYouTubeHistoryAvailable() }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current

    SettingsDialogSurface(onDismiss = { if (step != ResetStep.RUNNING) onDismiss() }) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(Res.string.reset_recommendations), style = MaterialTheme.typography.headlineSmallEmphasized)
            when (step) {
                ResetStep.CONFIRM, ResetStep.RUNNING -> {
                    Text(stringResource(Res.string.reset_recommendations_erased))
                    Text(stringResource(Res.string.reset_recommendations_kept))
                    Text(stringResource(Res.string.reset_recommendations_irreversible), color = MaterialTheme.colorScheme.error)
                    Text(stringResource(Res.string.reset_recommendations_account))
                    if (syncsAccount) {
                        Text(stringResource(Res.string.reset_recommendations_sync_warning))
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { skipAccountHistory = !skipAccountHistory },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = skipAccountHistory, onCheckedChange = { skipAccountHistory = it })
                            Text(stringResource(Res.string.reset_recommendations_skip_account_history), Modifier.weight(1f))
                        }
                    }
                    onBackup?.let { backUp ->
                        TextButton(
                            onClick = {
                                onDismiss()
                                backUp()
                            },
                            enabled = step == ResetStep.CONFIRM,
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(stringResource(Res.string.reset_recommendations_backup_first))
                        }
                    }
                }

                ResetStep.DONE -> {
                    Text(stringResource(Res.string.reset_recommendations_done))
                    Text(stringResource(Res.string.reset_recommendations_account))
                    TextButton(
                        onClick = { val _ = runCatching { uriHandler.openUri(YOUTUBE_ACTIVITY_URL) } },
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(stringResource(Res.string.reset_recommendations_open_activity))
                    }
                }

                ResetStep.FAILED -> {
                    Text(stringResource(Res.string.reset_recommendations_failed), color = MaterialTheme.colorScheme.error)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                if (step == ResetStep.CONFIRM || step == ResetStep.RUNNING) {
                    TextButton(onClick = onDismiss, enabled = step == ResetStep.CONFIRM, shapes = ButtonDefaults.shapes()) {
                        Text(stringResource(Res.string.cancel))
                    }
                    Button(
                        onClick = {
                            step = ResetStep.RUNNING
                            scope.launch {
                                step =
                                    try {
                                        withContext(NonCancellable) {
                                            RecommendationReset.reset(database, syncsAccount && skipAccountHistory)
                                        }
                                        ResetStep.DONE
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (_: Exception) {
                                        ResetStep.FAILED
                                    }
                            }
                        },
                        enabled = step == ResetStep.CONFIRM,
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(stringResource(Res.string.reset_recommendations_confirm))
                    }
                } else {
                    Button(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
                        Text(stringResource(Res.string.close))
                    }
                }
            }
        }
    }
}

/** Lets a dialog built by a settings registry ask the settings screen to open the backup page. */
internal object SettingsBackupRequest {
    var pending by mutableStateOf(false)
}
