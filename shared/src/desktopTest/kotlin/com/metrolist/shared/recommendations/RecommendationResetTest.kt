package com.metrolist.shared.recommendations

import androidx.room3.RoomRawQuery
import com.metrolist.shared.db.entities.PlaylistEntity
import com.metrolist.shared.db.entities.PlaylistSongMap
import com.metrolist.shared.db.entities.RelatedSongMap
import com.metrolist.shared.db.entities.SearchHistory
import com.metrolist.shared.db.entities.SongEntity
import com.metrolist.shared.db.entities.SpeedDialItem
import com.metrolist.shared.db.getDatabaseBuilder
import com.metrolist.shared.db.history
import com.metrolist.shared.db.recordHistoryPlay
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.settings.Settings
import com.russhwolf.settings.MapSettings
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

                dao.insert(SearchHistory(query = "song"))
                Settings.replaceSharedForTest(Settings(MapSettings()))
                Settings.shared.searchHistory = "song"
                Settings.shared.lastHomePageJson = "{}"
                Settings.shared.visitorData = "visitor"
                Settings.shared.innerTubeCookie = "cookie"
                Settings.shared.ytmSync = true

                // Unselected categories stay.
                RecommendationReset.reset(
                    database,
                    ResetSelection(listeningHistory = false, searchHistory = true, homeData = false),
                    skipOlderAccountHistory = true,
                )

                assertEquals("", Settings.shared.searchHistory)
                assertTrue(dao.historyIds(RoomRawQuery("SELECT id FROM search_history")).isEmpty())
                assertEquals(0L, Settings.shared.accountHistoryCutoffMs)
                assertEquals(1, database.history().size)
                assertTrue(dao.hasRelatedSongs("aaaaaaaaaaa"))

                RecommendationReset.reset(
                    database,
                    ResetSelection(),
                    skipOlderAccountHistory = true,
                    freshVisitorData = "other",
                )

                // The signed-in session is never touched.
                assertEquals("cookie", Settings.shared.innerTubeCookie)
                assertEquals("visitor", Settings.shared.visitorData)
                assertTrue(Settings.shared.ytmSync)
                assertEquals("", Settings.shared.lastHomePageJson)
                assertTrue(Settings.shared.accountHistoryCutoffMs > 0L)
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
