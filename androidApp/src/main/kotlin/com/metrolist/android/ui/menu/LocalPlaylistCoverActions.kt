package com.metrolist.android.ui.menu

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.metrolist.android.utils.launchSafely
import com.metrolist.android.utils.readPlaylistCover
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.playlist_cover_update_failed
import com.metrolist.shared.generated.resources.playlist_cover_updated
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.playlist.clearLocalPlaylistCover
import com.metrolist.shared.playlist.setLocalPlaylistCover
import com.metrolist.shared.ui.menu.LocalPlaylistCoverActions
import com.metrolist.shared.ui.menu.canHaveOwnCover
import com.metrolist.shared.ui.menu.hasOwnCover
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import java.io.File

/**
 * Choosing uses the system photo picker, which needs no permission. The picture is cropped to the centered square,
 * scaled to at most 1024 px and stored in the app's `playlist_covers` directory. [onDismiss] closes the menu once the
 * flow is over; it must not run earlier, or the picker's result would have no screen left to return to.
 */
@Composable
fun rememberLocalPlaylistCoverActions(
    playlist: PlaylistItem,
    onDismiss: () -> Unit,
): LocalPlaylistCoverActions {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val database: MusicDatabase = koinInject()
    val directory = remember { File(context.filesDir, "playlist_covers") }
    val updatedText = stringResource(Res.string.playlist_cover_updated)
    val failedText = stringResource(Res.string.playlist_cover_update_failed)
    val playlistId = playlist.id

    fun finish(result: Result<Unit>) {
        Toast.makeText(context, if (result.isSuccess) updatedText else failedText, Toast.LENGTH_SHORT).show()
        onDismiss()
    }

    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri == null) {
                onDismiss()
                return@rememberLauncherForActivityResult
            }
            scope.launch {
                val jpeg =
                    withContext(Dispatchers.IO) {
                        try {
                            requireNotNull(context.contentResolver.openInputStream(uri)).use { readPlaylistCover(it, square = true) }
                        } catch (error: CancellationException) {
                            throw error
                        } catch (_: Exception) {
                            null
                        }
                    }
                finish(
                    if (jpeg == null) {
                        Result.failure(IllegalArgumentException("The picture could not be read"))
                    } else {
                        setLocalPlaylistCover(database, directory, playlistId, jpeg)
                    },
                )
            }
        }

    if (!playlist.canHaveOwnCover()) return LocalPlaylistCoverActions.None
    return LocalPlaylistCoverActions(
        change = {
            picker.launchSafely(context, PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        remove =
            if (playlist.hasOwnCover()) {
                { scope.launch { finish(clearLocalPlaylistCover(database, playlistId)) } }
            } else {
                null
            },
    )
}
