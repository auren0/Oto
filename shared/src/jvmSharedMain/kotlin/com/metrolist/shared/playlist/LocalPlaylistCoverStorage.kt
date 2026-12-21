package com.metrolist.shared.playlist

import com.metrolist.shared.api.YouTubeRepository
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.withDatabaseTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import java.io.File
import kotlin.time.Clock

private const val COVER_DIRECTORY_NAME = "playlist_covers"

/**
 * Stores [jpeg] in [directory] as the own cover of the local playlist [playlistId] and points the playlist at it. The
 * file name carries the time, so an image cache never serves the previous picture; the previous file is deleted once
 * the playlist points at the new one.
 */
suspend fun setLocalPlaylistCover(
    database: MusicDatabase,
    directory: File,
    playlistId: String,
    jpeg: ByteArray,
): Result<Unit> =
    playlistMutation {
        require(jpeg.isNotEmpty()) { "Playlist cover image must not be empty" }
        val target = File(directory, "${playlistId}_${Clock.System.now().toEpochMilliseconds()}.jpg")
        withContext(Dispatchers.IO) {
            directory.mkdirs()
            target.writeBytes(jpeg)
        }
        val previous =
            try {
                database.withDatabaseTransaction {
                    val current = database.dao().findPlaylistEntity(playlistId) ?: throw NoSuchElementException()
                    database.dao().upsert(
                        current.copy(
                            customThumbnailUrl = target.absolutePath,
                            thumbnailUrl = current.thumbnailUrl.takeUnless { it == current.customThumbnailUrl },
                            lastUpdateTime = Clock.System.now().toLocalDateTime(TimeZone.UTC),
                        ),
                    )
                    current.customThumbnailUrl
                }
            } catch (error: Throwable) {
                withContext(NonCancellable + Dispatchers.IO) { target.delete() }
                throw error
            }
        PlaylistChanges.notifyChanged(playlistId)
        discardLocalPlaylistCoverFile(previous)
    }

/** Removes the own cover of the local playlist [playlistId], so it shows its first track again. */
suspend fun clearLocalPlaylistCover(
    database: MusicDatabase,
    playlistId: String,
): Result<Unit> =
    playlistMutation {
        val previous =
            database.withDatabaseTransaction {
                val current = database.dao().findPlaylistEntity(playlistId) ?: throw NoSuchElementException()
                database.dao().upsert(
                    current.copy(
                        customThumbnailUrl = null,
                        // Older versions stored the same picture in both fields.
                        thumbnailUrl = current.thumbnailUrl.takeUnless { it == current.customThumbnailUrl },
                        lastUpdateTime = Clock.System.now().toLocalDateTime(TimeZone.UTC),
                    ),
                )
                current.customThumbnailUrl
            }
        PlaylistChanges.notifyChanged(playlistId)
        discardLocalPlaylistCoverFile(previous)
    }

/** Deletes the playlist like [deleteStoredPlaylist] and then the picture file of its own cover. */
suspend fun deleteStoredPlaylistAndCover(
    database: MusicDatabase,
    repository: YouTubeRepository,
    id: String,
): Result<Unit> {
    val cover = database.dao().findPlaylistEntity(id)?.customThumbnailUrl
    return deleteStoredPlaylist(database, repository, id).onSuccess { discardLocalPlaylistCoverFile(cover) }
}

/** Deletes a cover file, but only inside a `playlist_covers` directory, never a path the playlist merely names. */
suspend fun discardLocalPlaylistCoverFile(path: String?) {
    if (path.isNullOrBlank()) return
    withContext(Dispatchers.IO) {
        val file = File(path)
        if (file.parentFile?.name == COVER_DIRECTORY_NAME) file.delete()
    }
}
