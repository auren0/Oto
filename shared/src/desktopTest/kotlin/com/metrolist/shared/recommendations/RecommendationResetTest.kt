package com.metrolist.shared.recommendations

import com.metrolist.shared.db.entities.PlaylistEntity
import com.metrolist.shared.db.entities.PlaylistSongMap
import com.metrolist.shared.db.entities.RelatedSongMap
import com.metrolist.shared.db.entities.SongEntity
import com.metrolist.shared.db.entities.SpeedDialItem
import com.metrolist.shared.db.getDatabaseBuilder
import com.metrolist.shared.db.history
import com.metrolist.shared.db.recordHistoryPlay
import com.metrolist.shared.model.SongItem
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class RecommendationResetTest {
    @Test
    fun resetErasesListeningDataAndKeepsLibrary() =
        runBlocking {
            val directory = Files.createTempDirectory("recommendation-reset").toFile()
            val database = getDatabaseBuilder(directory.resolve("metrolist.db")).build()
            try {
                val dao = database.dao()
                dao.upsert(SongEntity(id = "aaaaaaaaaaa", title = "Liked", liked = true))
                dao.upsert(SongEntity(id = "bbbbbbbbbbb", title = "Related"))
                val playlist = PlaylistEntity(name = "Mine")
                dao.insert(playlist)
                dao.insert(PlaylistSongMap(playlistId = playlist.id, songId = "aaaaaaaaaaa"))
                database.recordHistoryPlay(
                    SongItem(id = "aaaaaaaaaaa", title = "Liked", thumbnail = null, artists = emptyList(), album = null),
                    playedAt = 1_700_000_000_000,
                    playTimeMs = 60_000,
                )
                dao.insert(RelatedSongMap(songId = "aaaaaaaaaaa", relatedSongId = "bbbbbbbbbbb"))
                database.speedDialDao().insert(SpeedDialItem(id = "aaaaaaaaaaa", title = "Liked", type = "SONG"))

                database.clearRecommendationData()

                assertTrue(database.history().isEmpty())
                assertEquals(0, dao.eventCount().first())
                assertFalse(dao.hasRelatedSongs("aaaaaaaaaaa"))
                assertTrue(database.speedDialDao().getAllOnce().isEmpty())
                val song = assertNotNull(dao.getSongById("aaaaaaaaaaa")).song
                assertEquals(0L, song.totalPlayTime)
                assertTrue(song.liked)
                assertNotNull(dao.playlist(playlist.id).first()).let { assertEquals(1, it.songCount) }
            } finally {
                database.close()
                val _ = directory.deleteRecursively()
            }
        }
}
