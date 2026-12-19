package com.metrolist.shared.recommendations

import com.metrolist.shared.auth.AuthManager
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.withDatabaseTransaction
import com.metrolist.shared.playback.PendingYouTubePlaybackReportStore
import com.metrolist.shared.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.time.Clock

/** What a reset erases on this device. */
data class ResetSelection(
    val listeningHistory: Boolean = true,
    val searchHistory: Boolean = true,
    val homeData: Boolean = true,
) {
    val isEmpty: Boolean get() = !listeningHistory && !searchHistory && !homeData
}

/** Erases the local data that personalizes recommendations. Likes, playlists, library and downloads stay. */
object RecommendationReset {
    private val resetCount = MutableStateFlow(0)

    /** Changes after every reset, so that in-memory recommendation state can be dropped. */
    val generation: StateFlow<Int> = resetCount.asStateFlow()

    /**
     * [hiddenAccountSearches] are account searches to stop showing when the account itself is left alone.
     * [freshVisitorData] replaces the anonymous YouTube visitor and is ignored while signed in.
     */
    suspend fun reset(
        database: MusicDatabase,
        selection: ResetSelection,
        skipOlderAccountHistory: Boolean,
        hiddenAccountSearches: Collection<String> = emptyList(),
        freshVisitorData: String? = null,
    ) {
        val previousCutoff = Settings.shared.accountHistoryCutoffMs
        // Set first so that an account history sync already running cannot bring erased plays back.
        if (selection.listeningHistory) {
            Settings.shared.accountHistoryCutoffMs = if (skipOlderAccountHistory) Clock.System.now().toEpochMilliseconds() else 0L
        }
        try {
            database.clearRecommendationData(selection)
        } catch (error: Throwable) {
            Settings.shared.accountHistoryCutoffMs = previousCutoff
            throw error
        }
        // Plays still waiting to be reported would put the erased history back into the account.
        if (selection.listeningHistory) PendingYouTubePlaybackReportStore.clear()
        if (selection.searchHistory) {
            Settings.shared.searchHistory = ""
            Settings.shared.recentPlayedSearchSongsJson = ""
            HiddenAccountSearches.hide(hiddenAccountSearches)
        }
        Settings.shared.lastHomePageJson = ""
        if (selection.homeData && freshVisitorData != null && Settings.shared.innerTubeCookie.isBlank()) {
            Settings.shared.visitorData = freshVisitorData
            AuthManager().restorePersistedSession()
        }
        resetCount.update { it + 1 }
    }
}

internal suspend fun MusicDatabase.clearRecommendationData(selection: ResetSelection) {
    withDatabaseTransaction {
        if (selection.listeningHistory) {
            dao().deleteAllHistorySnapshots()
            dao().deleteAllEvents()
            dao().resetAllPlayTimes()
        }
        if (selection.searchHistory) dao().clearSearchHistory()
        if (selection.homeData) {
            dao().deleteAllRelatedSongs()
            speedDialDao().deleteAll()
        }
    }
}
