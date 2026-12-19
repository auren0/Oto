@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@file:Suppress("FunctionName")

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
import androidx.compose.material3.LinearProgressIndicator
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
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.cancel
import com.metrolist.shared.generated.resources.close
import com.metrolist.shared.generated.resources.reset_recommendations
import com.metrolist.shared.generated.resources.reset_recommendations_account_cancelled
import com.metrolist.shared.generated.resources.reset_recommendations_account_failed
import com.metrolist.shared.generated.resources.reset_recommendations_backup_first
import com.metrolist.shared.generated.resources.reset_recommendations_confirm
import com.metrolist.shared.generated.resources.reset_recommendations_delete_account
import com.metrolist.shared.generated.resources.reset_recommendations_delete_account_needs_sync
import com.metrolist.shared.generated.resources.reset_recommendations_delete_account_warning
import com.metrolist.shared.generated.resources.reset_recommendations_deleting_search
import com.metrolist.shared.generated.resources.reset_recommendations_deleting_watch
import com.metrolist.shared.generated.resources.reset_recommendations_done_account
import com.metrolist.shared.generated.resources.reset_recommendations_done_list
import com.metrolist.shared.generated.resources.reset_recommendations_done_new_visitor
import com.metrolist.shared.generated.resources.reset_recommendations_done_old_visitor
import com.metrolist.shared.generated.resources.reset_recommendations_done_unchanged
import com.metrolist.shared.generated.resources.reset_recommendations_failed
import com.metrolist.shared.generated.resources.reset_recommendations_irreversible
import com.metrolist.shared.generated.resources.reset_recommendations_kept
import com.metrolist.shared.generated.resources.reset_recommendations_open_activity
import com.metrolist.shared.generated.resources.reset_recommendations_option_history
import com.metrolist.shared.generated.resources.reset_recommendations_option_home
import com.metrolist.shared.generated.resources.reset_recommendations_option_search
import com.metrolist.shared.generated.resources.reset_recommendations_searches_not_hidden
import com.metrolist.shared.generated.resources.reset_recommendations_signed_in
import com.metrolist.shared.generated.resources.reset_recommendations_signed_out
import com.metrolist.shared.generated.resources.reset_recommendations_skip_account_history
import com.metrolist.shared.generated.resources.reset_recommendations_sync_warning
import com.metrolist.shared.recommendations.RecommendationReset
import com.metrolist.shared.recommendations.ResetSelection
import com.metrolist.shared.recommendations.deleteAccountWatchHistory
import com.metrolist.shared.recommendations.loadAccountSearches
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.state.GlobalInnerTube
import com.metrolist.shared.state.GlobalYouTubeRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val YOUTUBE_ACTIVITY_URL = "https://myactivity.google.com/product/youtube"

private enum class ResetStep { CONFIRM, DELETING_ACCOUNT, RUNNING, DONE, FAILED, ACCOUNT_FAILED, ACCOUNT_CANCELLED }

@Composable
internal fun ResetRecommendationsDialog(
    database: MusicDatabase,
    onBackup: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    var step by remember { mutableStateOf(ResetStep.CONFIRM) }
    var selection by remember { mutableStateOf(ResetSelection()) }
    var skipAccountHistory by remember { mutableStateOf(true) }
    var deleteFromAccount by remember { mutableStateOf(false) }
    var watchRemoved by remember { mutableStateOf<Int?>(null) }
    var searchRemoved by remember { mutableStateOf<Int?>(null) }
    var searchesNotHidden by remember { mutableStateOf(false) }
    var newVisitor by remember { mutableStateOf(false) }
    var accountJob by remember { mutableStateOf<Job?>(null) }
    val repository = remember { GlobalYouTubeRepository.instance }
    val signedIn = remember { Settings.shared.innerTubeCookie.isNotBlank() }
    val historySync = remember { repository.isHistorySyncEnabled() }
    val syncsAccount = remember { Settings.shared.ytmSync && repository.isYouTubeHistoryAvailable() }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current

    val deletesWatchHistory = deleteFromAccount && selection.listeningHistory && historySync
    val deletesSearches = deleteFromAccount && selection.searchHistory
    val busy = step == ResetStep.RUNNING || step == ResetStep.DELETING_ACCOUNT

    fun start() {
        val chosen = selection
        val removeWatch = deletesWatchHistory
        val removeSearches = deletesSearches
        step = if (removeWatch || removeSearches) ResetStep.DELETING_ACCOUNT else ResetStep.RUNNING
        accountJob =
            scope.launch {
                try {
                    if (removeWatch) {
                        watchRemoved = 0
                        deleteAccountWatchHistory(repository) { watchRemoved = it }
                    }
                    if (removeSearches) {
                        searchRemoved = 0
                        repository.clearSearchHistory(emptyList()) { searchRemoved = it }
                    }
                } catch (cancelled: CancellationException) {
                    // A changed session cancels the request without cancelling this job.
                    ensureActive()
                    step = ResetStep.ACCOUNT_FAILED
                    return@launch
                } catch (_: Exception) {
                    step = ResetStep.ACCOUNT_FAILED
                    return@launch
                }
                step = ResetStep.RUNNING
                step =
                    try {
                        withContext(NonCancellable) {
                            val hidden =
                                if (chosen.searchHistory && signedIn && !removeSearches) {
                                    loadAccountSearches(repository).also { searchesNotHidden = it == null }
                                } else {
                                    null
                                }
                            val visitor =
                                if (chosen.homeData && !signedIn) {
                                    runCatching { GlobalInnerTube.instance.fetchFreshVisitorData() }
                                        .getOrNull()
                                        ?.takeIf(String::isNotBlank)
                                } else {
                                    null
                                }
                            newVisitor = visitor != null
                            RecommendationReset.reset(
                                database = database,
                                selection = chosen,
                                skipOlderAccountHistory = removeWatch || !syncsAccount || skipAccountHistory,
                                hiddenAccountSearches = hidden.orEmpty(),
                                freshVisitorData = visitor,
                            )
                        }
                        ResetStep.DONE
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        ResetStep.FAILED
                    }
            }
    }

    SettingsDialogSurface(onDismiss = { if (!busy) onDismiss() }) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(Res.string.reset_recommendations), style = MaterialTheme.typography.headlineSmallEmphasized)
            when (step) {
                ResetStep.CONFIRM -> {
                    ResetOption(Res.string.reset_recommendations_option_history, selection.listeningHistory) {
                        selection = selection.copy(listeningHistory = it)
                    }
                    ResetOption(Res.string.reset_recommendations_option_search, selection.searchHistory) {
                        selection = selection.copy(searchHistory = it)
                    }
                    ResetOption(Res.string.reset_recommendations_option_home, selection.homeData) {
                        selection = selection.copy(homeData = it)
                    }
                    Text(stringResource(Res.string.reset_recommendations_kept))
                    Text(stringResource(Res.string.reset_recommendations_irreversible), color = MaterialTheme.colorScheme.error)
                    Text(
                        stringResource(
                            if (signedIn) {
                                Res.string.reset_recommendations_signed_in
                            } else {
                                Res.string.reset_recommendations_signed_out
                            },
                        ),
                    )
                    if (syncsAccount && selection.listeningHistory && !deletesWatchHistory) {
                        Text(stringResource(Res.string.reset_recommendations_sync_warning))
                        ResetOption(Res.string.reset_recommendations_skip_account_history, skipAccountHistory) {
                            skipAccountHistory = it
                        }
                    }
                    if (signedIn && (selection.listeningHistory || selection.searchHistory)) {
                        ResetOption(Res.string.reset_recommendations_delete_account, deleteFromAccount) {
                            deleteFromAccount = it
                        }
                        Text(
                            stringResource(Res.string.reset_recommendations_delete_account_warning),
                            color = MaterialTheme.colorScheme.error,
                        )
                        if (selection.listeningHistory && !historySync) {
                            Text(stringResource(Res.string.reset_recommendations_delete_account_needs_sync))
                        }
                    }
                    onBackup?.let { backUp ->
                        TextButton(
                            onClick = {
                                onDismiss()
                                backUp()
                            },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(stringResource(Res.string.reset_recommendations_backup_first))
                        }
                    }
                }

                ResetStep.DELETING_ACCOUNT, ResetStep.RUNNING -> {
                    if (step == ResetStep.DELETING_ACCOUNT) {
                        watchRemoved?.let { Text(stringResource(Res.string.reset_recommendations_deleting_watch, it)) }
                        searchRemoved?.let { Text(stringResource(Res.string.reset_recommendations_deleting_search, it)) }
                    }
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }

                ResetStep.DONE -> {
                    Text(stringResource(Res.string.reset_recommendations_done_list))
                    if (selection.listeningHistory) Text(stringResource(Res.string.reset_recommendations_option_history))
                    if (selection.searchHistory) Text(stringResource(Res.string.reset_recommendations_option_search))
                    if (selection.homeData) Text(stringResource(Res.string.reset_recommendations_option_home))
                    if (searchesNotHidden) {
                        Text(
                            stringResource(Res.string.reset_recommendations_searches_not_hidden),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    if (deletesWatchHistory || deletesSearches) {
                        Text(stringResource(Res.string.reset_recommendations_done_account))
                    }
                    if (signedIn) {
                        if (!deletesWatchHistory) Text(stringResource(Res.string.reset_recommendations_done_unchanged))
                    } else if (selection.homeData) {
                        Text(
                            stringResource(
                                if (newVisitor) {
                                    Res.string.reset_recommendations_done_new_visitor
                                } else {
                                    Res.string.reset_recommendations_done_old_visitor
                                },
                            ),
                        )
                    }
                    MyActivityButton { val _ = runCatching { uriHandler.openUri(YOUTUBE_ACTIVITY_URL) } }
                }

                ResetStep.FAILED -> {
                    Text(stringResource(Res.string.reset_recommendations_failed), color = MaterialTheme.colorScheme.error)
                }

                ResetStep.ACCOUNT_FAILED, ResetStep.ACCOUNT_CANCELLED -> {
                    val removed = (watchRemoved ?: 0) + (searchRemoved ?: 0)
                    Text(
                        stringResource(
                            if (step == ResetStep.ACCOUNT_FAILED) {
                                Res.string.reset_recommendations_account_failed
                            } else {
                                Res.string.reset_recommendations_account_cancelled
                            },
                            removed,
                        ),
                        color = MaterialTheme.colorScheme.error,
                    )
                    MyActivityButton { val _ = runCatching { uriHandler.openUri(YOUTUBE_ACTIVITY_URL) } }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                if (step == ResetStep.CONFIRM || busy) {
                    TextButton(
                        onClick = {
                            if (step == ResetStep.DELETING_ACCOUNT) {
                                accountJob?.cancel()
                                step = ResetStep.ACCOUNT_CANCELLED
                            } else {
                                onDismiss()
                            }
                        },
                        enabled = step != ResetStep.RUNNING,
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(stringResource(Res.string.cancel))
                    }
                    Button(
                        onClick = ::start,
                        enabled = step == ResetStep.CONFIRM && !selection.isEmpty,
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

@Composable
private fun ResetOption(
    label: StringResource,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(stringResource(label), Modifier.weight(1f))
    }
}

@Composable
private fun MyActivityButton(onClick: () -> Unit) {
    TextButton(onClick = onClick, shapes = ButtonDefaults.shapes()) {
        Text(stringResource(Res.string.reset_recommendations_open_activity))
    }
}

/** Lets a dialog built by a settings registry ask the settings screen to open the backup page. */
internal object SettingsBackupRequest {
    var pending by mutableStateOf(false)
}
