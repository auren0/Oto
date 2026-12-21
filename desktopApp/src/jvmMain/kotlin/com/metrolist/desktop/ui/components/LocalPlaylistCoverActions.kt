package com.metrolist.desktop.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.metrolist.desktop.state.app.AppState
import com.metrolist.desktop.utils.pickDesktopFile
import com.metrolist.desktop.utils.playlistCoverExtensions
import com.metrolist.desktop.utils.readSquarePlaylistCover
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.playlist_cover_update_failed
import com.metrolist.shared.generated.resources.playlist_cover_updated
import com.metrolist.shared.generated.resources.playlist_menu_change_cover
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.playlist.clearLocalPlaylistCover
import com.metrolist.shared.playlist.setLocalPlaylistCover
import com.metrolist.shared.ui.menu.LocalPlaylistCoverActions
import com.metrolist.shared.ui.menu.canHaveOwnCover
import com.metrolist.shared.ui.menu.hasOwnCover
import com.metrolist.shared.utils.XdgUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import java.io.File

/**
 * Menu actions for the own cover of a local playlist. Choosing opens the system file dialog; the picture is cropped to
 * the centered square, scaled to at most 1024 px and stored in the `playlist_covers` directory of the app data.
 * [onDismiss] closes the menu once the flow is over.
 */
@Composable
fun rememberLocalPlaylistCoverActions(
    playlist: PlaylistItem,
    onDismiss: () -> Unit,
): LocalPlaylistCoverActions {
    val scope = rememberCoroutineScope()
    val database: MusicDatabase = koinInject()
    val directory = remember { File(XdgUtils.getXdgDataHome(), "symphon/playlist_covers") }
    val dialogTitle = stringResource(Res.string.playlist_menu_change_cover)
    val updatedText = stringResource(Res.string.playlist_cover_updated)
    val failedText = stringResource(Res.string.playlist_cover_update_failed)
    val playlistId = playlist.id

    fun report(result: Result<Unit>) {
        scope.launch { AppState.snackbarHostState.showSnackbar(if (result.isSuccess) updatedText else failedText) }
        onDismiss()
    }

    if (!playlist.canHaveOwnCover()) return LocalPlaylistCoverActions.None
    return LocalPlaylistCoverActions(
        change = {
            scope.launch {
                val file =
                    try {
                        pickDesktopFile(dialogTitle, playlistCoverExtensions.toList())
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        report(Result.failure(IllegalStateException("The file dialog failed")))
                        return@launch
                    }
                if (file == null) {
                    onDismiss()
                    return@launch
                }
                val jpeg =
                    withContext(Dispatchers.IO) {
                        try {
                            readSquarePlaylistCover(file)
                        } catch (error: CancellationException) {
                            throw error
                        } catch (_: Exception) {
                            null
                        }
                    }
                report(
                    if (jpeg == null) {
                        Result.failure(IllegalArgumentException("The picture could not be read"))
                    } else {
                        setLocalPlaylistCover(database, directory, playlistId, jpeg)
                    },
                )
            }
        },
        remove =
            if (playlist.hasOwnCover()) {
                { scope.launch { report(clearLocalPlaylistCover(database, playlistId)) } }
            } else {
                null
            },
    )
}
