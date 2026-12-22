package com.metrolist.shared.viewmodels

import com.metrolist.innertubex.InnerTube
import com.metrolist.shared.api.YouTubeRepository
import com.metrolist.shared.db.getDatabaseBuilder
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.playlist.LibraryBookmarkMutations
import com.metrolist.shared.playlist.createStoredLocalPlaylist
import com.metrolist.shared.playlist.createStoredPlaylist
import com.metrolist.shared.settings.Settings
import com.russhwolf.settings.MapSettings
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Test
import java.nio.file.Files
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class LibraryNewPlaylistTest {
    @Test
    fun anOpenLibraryShowsANewPlaylistWithoutBeingReopened() =
        withLibrary(cookie = "") { database, repository, scope ->
            val viewModel = LibraryViewModel(scope, database, repository = repository, syncRetryDelays = emptyList())
            viewModel.setActive(true)
            withTimeout(30_000) { viewModel.uiState.first { !it.isLoading } }

            val id = createStoredLocalPlaylist(database, "Fresh").getOrThrow().id

            withTimeout(10_000) { viewModel.uiState.first { state -> state.items.any { it.id == id } } }
        }

    @Test
    fun aSyncThatDoesNotListANewPlaylistYetKeepsItInTheLibrary() =
        withLibrary(cookie = "SAPISID=test") { database, repository, scope ->
            scope.cancel()
            val viewModel = LibraryViewModel(scope, database, repository = repository)
            val id = createStoredPlaylist(database, repository, "New").getOrThrow()

            suspend fun sync(vararg listed: PlaylistItem) =
                viewModel.synchronizeRemote(
                    database,
                    listed.toList(),
                    emptyList(),
                    emptyList(),
                    reconcile = true,
                    bookmarkSnapshot = LibraryBookmarkMutations.capture(),
                )
            sync()
            assertNotNull(database.dao().findPlaylistEntity(id)?.bookmarkedAt)

            // Once YouTube has listed it, a later absence is a removal made elsewhere.
            sync(PlaylistItem(id, "New", null))
            sync()
            assertNull(database.dao().findPlaylistEntity(id)?.bookmarkedAt)
        }

    private fun withLibrary(
        cookie: String,
        block: suspend (com.metrolist.shared.db.MusicDatabase, YouTubeRepository, CoroutineScope) -> Unit,
    ) = runBlocking {
        val path = Files.createTempFile("library-new-playlist", ".db")
        Files.deleteIfExists(path)
        val database = getDatabaseBuilder(path.toFile()).build()
        val client =
            HttpClient(
                MockEngine {
                    respond("""{"playlistId":"PLfresh"}""", headers = headersOf(HttpHeaders.ContentType, "application/json"))
                },
            ) { install(ContentNegotiation) { json() } }
        val tube = InnerTube(client, retryDelay = {}).apply { if (cookie.isNotEmpty()) this.cookie = cookie }
        val scope = CoroutineScope(Job() + Dispatchers.Default)
        Settings.replaceSharedForTest(Settings(MapSettings()))
        try {
            block(database, YouTubeRepository(tube), scope)
        } finally {
            scope.coroutineContext[Job]?.cancel()
            scope.coroutineContext[Job]?.join()
            Settings.replaceSharedForTest(null)
            tube.close()
            client.close()
            database.close()
            Files.deleteIfExists(path)
        }
    }
}
